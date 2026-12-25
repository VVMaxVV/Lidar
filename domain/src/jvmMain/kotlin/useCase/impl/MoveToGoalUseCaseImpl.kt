package useCase.impl

import exception.CurrentPositionNotDefinedException
import exception.GoalPointNotDefinedException
import exception.PathNotExistException
import kotlinx.coroutines.delay
import model.Point
import repository.CurrentPositionRepository
import repository.GoalPointRepository
import repository.TrajectoryRepository
import useCase.GetPathUseCase
import useCase.IsMovePossibleUseCase
import useCase.MoveToGoalUseCase
import useCase.SetCurrentPositionUseCase
import util.COORDINATE_TOLERANCE
import kotlin.math.abs
import kotlin.math.atan2

private const val STEP_DELAY_MS = 100L
private const val ROTATION_STEP = 10.0
private const val ANGLE_TOLERANCE = 0.5

internal class MoveToGoalUseCaseImpl(
    private val currentPositionRepository: CurrentPositionRepository,
    private val getPathUseCase: GetPathUseCase,
    private val goalPointRepository: GoalPointRepository,
    private val isMovePossibleUseCase: IsMovePossibleUseCase,
    private val setCurrentPositionUseCase: SetCurrentPositionUseCase,
    private val trajectoryRepository: TrajectoryRepository,
) : MoveToGoalUseCase {
    override suspend fun execute() {
        currentPosition()
        val goal = goalPointRepository.getGoalPoint().value ?: throw GoalPointNotDefinedException()
        while (currentPosition().currentCoordinates.getDistance(goal) > 1 + COORDINATE_TOLERANCE) {
            val path = getPathUseCase.execute(currentPosition().currentCoordinates, goal)
            if (path.isEmpty()) throw PathNotExistException()
            follow(path)
            // Always suspend before replanning, so that the loop can be cancelled.
            delay(STEP_DELAY_MS)
        }
    }

    private suspend fun follow(path: List<Point>) {
        // The path keeps its distance from walls only between its points, so the robot goes to the first
        // one too. It is less than a step away and needs no turn.
        if (!moveTo(path.first())) return
        for ((from, point) in path.zipWithNext()) {
            rotateUntil(Math.toDegrees(atan2(point.y - from.y, point.x - from.x)) - 90)
            if (!moveTo(point)) return
        }
    }

    /** Returns false if a wall is in the way. */
    private suspend fun moveTo(point: Point): Boolean {
        val position = currentPosition()
        if (position.currentCoordinates == point) return true
        if (!isMovePossibleUseCase.execute(point)) return false
        setCurrentPositionUseCase.execute(position.movedTo(point))
        trajectoryRepository.addPoint(point)
        delay(STEP_DELAY_MS)
        return true
    }

    private suspend fun rotateUntil(target: Double) {
        while (true) {
            val position = currentPosition()
            val heading = position.currentTiltAngle.degrees
            // Shortest signed turn, in -180..180
            val turn = ((target - heading) % 360 + 540) % 360 - 180
            if (abs(turn) < ANGLE_TOLERANCE) return
            setCurrentPositionUseCase.execute(
                position.rotatedBy(turn.coerceIn(-ROTATION_STEP, ROTATION_STEP)),
            )
            delay(STEP_DELAY_MS)
        }
    }

    private fun currentPosition() =
        currentPositionRepository.getCurrentPosition().value ?: throw CurrentPositionNotDefinedException()
}
