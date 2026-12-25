package service

import model.Motion
import model.Point
import model.Position
import model.Robot
import repository.PathRepository
import util.COORDINATE_TOLERANCE
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow

/** How strongly a turn slows the robot down: the share of the speed is 0.125 at 90 degrees and 0.6 at 45. */
private const val CORNER_SLOWDOWN = 3

/** The share of the speed at the goal, and the distance to slow down from the highest speed to zero. */
private const val GOAL_SPEED = 0.2
private const val BRAKING_DISTANCE = 1.5

/** Speeds to try on a curve. */
private val CURVE_SPEEDS = listOf(1.0, 0.5, 0.25, 0.1)

/** A curve may come a little closer to the walls than the planned straight ways, or it would never fit beside them. */
private const val CURVE_CLEARANCE = (Robot.CLEARANCE + Robot.RADIUS) / 2

/** Time between two checked points of a curve, in seconds. */
private const val CURVE_STEP = 0.04

/** Enough steps for a turn back. A longer curve goes around its target. */
private const val MAX_CURVE_STEPS = 40

/** A robot that looks at its target with this error in degrees goes straight to it. */
private const val AIM_TOLERANCE = 1.0

/** Chooses how the autopilot drives. It knows only the walls that have been seen. */
internal class Steering(private val pathRepository: PathRepository) {
    /**
     * The fastest motion towards [target] whose curve stays clear, or null if there is something on the way.
     *
     * @param nextTurn degrees to turn at the target, or null if the robot stops there
     * @param seconds how long the motion lasts
     */
    fun steer(position: Position, target: Point, nextTurn: Double?, seconds: Double): Motion? {
        val passingSpeed = nextTurn?.let(::getCornerSpeed) ?: GOAL_SPEED
        val limit = CURVE_SPEEDS.firstOrNull { isCurveClear(position, target, passingSpeed, it) }
        if (limit != null) return aim(position, target, passingSpeed, limit, seconds)

        // In a narrow place or next to a wall the robot turns on the spot and then goes straight.
        if (!isPassable(position.currentCoordinates, target)) return null
        val isAimed = abs(position.turnTo(target)) < AIM_TOLERANCE
        return aim(position, target, passingSpeed, if (isAimed) 1.0 else 0.0, seconds)
    }

    /** Turns to the target and drives at the same time, slower if the turn is sharp or the target is near. */
    private fun aim(position: Position, target: Point, passingSpeed: Double, limit: Double, seconds: Double): Motion {
        val turn = position.turnTo(target)
        val distance = position.currentCoordinates.getDistance(target)
        return Motion(
            forward = minOf(
                limit,
                getCornerSpeed(turn),
                passingSpeed + distance / BRAKING_DISTANCE,
                // Not further than the target
                distance / (Robot.SPEED * seconds),
            ),
            turn = (turn / (Robot.ANGULAR_SPEED * seconds)).coerceIn(-1.0, 1.0),
        )
    }

    /** 1 straight ahead, 0 for a turn back. */
    private fun getCornerSpeed(turn: Double) = ((1 + cos(Math.toRadians(turn))) / 2).pow(CORNER_SLOWDOWN)

    private fun isCurveClear(start: Position, target: Point, passingSpeed: Double, limit: Double): Boolean {
        var position = start
        repeat(MAX_CURVE_STEPS) {
            val point = position.currentCoordinates
            if (abs(position.turnTo(target)) < AIM_TOLERANCE) return isRoomy(point, target)
            position = aim(position, target, passingSpeed, limit, CURVE_STEP).moveFreely(position, CURVE_STEP)
            if (!isRoomy(point, position.currentCoordinates)) return false
        }
        return false
    }

    private fun isRoomy(from: Point, to: Point) = pathRepository.getClearance(from, to) >= CURVE_CLEARANCE

    /** Whether a planned way still keeps its distance from everything seen. */
    fun isClear(from: Point, to: Point) =
        pathRepository.getClearance(from, to) >= Robot.CLEARANCE - 2 * COORDINATE_TOLERANCE

    /** Whether the robot fits there at all. If it is already too close to something, it may move away. */
    private fun isPassable(from: Point, to: Point) = pathRepository.getClearance(from, to) >=
        minOf(pathRepository.getClearance(from, from), Robot.RADIUS) - COORDINATE_TOLERANCE
}
