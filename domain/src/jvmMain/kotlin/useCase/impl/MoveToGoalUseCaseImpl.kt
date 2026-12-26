package useCase.impl

import exception.CurrentPositionNotDefinedException
import exception.GoalPointNotDefinedException
import exception.PathNotExistException
import exception.RobotStuckException
import model.Motion
import model.Point
import model.Position
import model.Robot
import model.headingTo
import repository.CurrentPositionRepository
import repository.GoalPointRepository
import repository.PathRepository
import repository.PlannedPathRepository
import service.SimulationLoop
import service.Steering
import useCase.GetPathUseCase
import useCase.IsMovePossibleUseCase
import useCase.MoveToGoalUseCase
import useCase.MoveUseCase
import kotlin.time.DurationUnit

/** From here the robot is put exactly at the goal. */
private const val GOAL_TOLERANCE = 0.01

/** A path point is passed at this distance: the robot still fits between the walls of the next part. */
private const val PASS_DISTANCE = Robot.CLEARANCE - Robot.RADIUS

/** The robot gives up when walls have stopped it so many times at one place, or when it only plans and does not go. */
private const val MAX_CONTACTS = 5
private const val MAX_PLANS = 100
private const val SAME_PLACE = 0.5

internal class MoveToGoalUseCaseImpl(
    private val currentPositionRepository: CurrentPositionRepository,
    private val goalPointRepository: GoalPointRepository,
    private val pathRepository: PathRepository,
    private val plannedPathRepository: PlannedPathRepository,
    private val getPathUseCase: GetPathUseCase,
    private val isMovePossibleUseCase: IsMovePossibleUseCase,
    private val moveUseCase: MoveUseCase,
    private val steering: Steering,
    private val loop: SimulationLoop,
) : MoveToGoalUseCase {
    /** What is left of the path to [goal], found while the algorithm had this [algorithmRevision]. */
    private class Route(val goal: Point, val algorithmRevision: Int, var points: List<Point>)

    /** The drive started last, only its path may be shown. */
    private var latestDrive: Any? = null

    override suspend fun execute() {
        val drive = Any()
        latestDrive = drive
        clearPlan()
        try {
            driveToGoal()
        } finally {
            // A cancelled drive ends only after its path search, and the next one can already show its own path.
            if (latestDrive === drive) clearPlan()
        }
    }

    private fun clearPlan() {
        plannedPathRepository.clearPath()
        pathRepository.forgetSearch()
    }

    private suspend fun driveToGoal() {
        var planningPlace = currentPosition().currentCoordinates
        goal()
        var route: Route? = null
        val contacts = mutableListOf<Point>()
        var plansHere = 0
        loop.run { elapsed ->
            if (finish()) return@run false

            val seconds = elapsed.toDouble(DurationUnit.SECONDS)
            var motion = route?.takeIf { isWanted(it) && isClear(it) }?.let { steer(it, seconds) }
            if (motion == null) {
                val here = currentPosition().currentCoordinates
                if (here.getDistance(planningPlace) > SAME_PLACE) {
                    planningPlace = here
                    plansHere = 0
                }
                if (++plansHere > MAX_PLANS) throw RobotStuckException()
                val planned = plan()
                route = planned
                motion = steer(planned, seconds) ?: throw RobotStuckException()
            }
            // Mostly the same list as in the last step, and then nobody is notified.
            route?.let { plannedPathRepository.setPath(it.points) }
            moveUseCase.execute(motion, elapsed).contact?.let { contact ->
                contacts.add(contact)
                if (contacts.count { it.getDistance(contact) < SAME_PLACE } >= MAX_CONTACTS) throw RobotStuckException()
                route = null
            }
            true
        }
    }

    private suspend fun finish(): Boolean {
        val position = currentPosition()
        val goal = goal()
        if (position.currentCoordinates.getDistance(goal) > GOAL_TOLERANCE) return false
        if (!isMovePossibleUseCase.execute(goal)) return false
        currentPositionRepository.setCurrentPosition(position.movedTo(goal))
        return true
    }

    private suspend fun plan(): Route {
        while (true) {
            val goal = goal()
            val revision = pathRepository.getAlgorithmRevision()
            val points = getPathUseCase.execute(currentPosition(), goal)
            // Another algorithm was selected during the search, so its result is out of date.
            if (revision != pathRepository.getAlgorithmRevision()) continue
            if (points.isEmpty()) throw PathNotExistException()
            return Route(goal, revision, points)
        }
    }

    /** Whether the user has not changed the goal or the algorithm since the search. */
    private fun isWanted(route: Route) =
        route.goal == goal() && route.algorithmRevision == pathRepository.getAlgorithmRevision()

    private fun steer(route: Route, seconds: Double): Motion? {
        val position = currentPosition()
        val here = position.currentCoordinates
        val points = route.points
        // Goes to the furthest point that it can reach directly, so it does not have to touch the others.
        val visible = (points.lastIndex downTo 1).firstOrNull { pathRepository.isWayClear(here, points[it]) }
        val isPassed = points.size > 1 && here.getDistance(points.first()) < PASS_DISTANCE
        val passed = visible ?: if (isPassed) 1 else 0
        if (passed > 0) route.points = points.drop(passed)

        val target = route.points.first()
        val nextTurn = route.points.getOrNull(1)?.let { here.headingTo(target).turnTo(target.headingTo(it)) }
        return steering.steer(position, target, nextTurn, seconds)
    }

    /** Whether nothing new has been seen on the ways that were clear before. */
    private fun isClear(route: Route) = route.points.zipWithNext().all { (from, to) ->
        steering.isClear(from, to) || !steering.isClear(from, from)
    }

    private fun currentPosition(): Position =
        currentPositionRepository.getCurrentPosition().value ?: throw CurrentPositionNotDefinedException()

    private fun goal() = goalPointRepository.getGoalPoint().value ?: throw GoalPointNotDefinedException()
}
