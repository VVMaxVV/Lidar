package model

import kotlin.math.atan2
import kotlin.math.hypot

/**
 * What the robot is told to do, in shares of its highest speeds, from -1 to 1.
 *
 * @param left sideways, without turning
 * @param turn counterclockwise
 */
data class Motion(val forward: Double = 0.0, val left: Double = 0.0, val turn: Double = 0.0) {
    /**
     * Where the robot gets from [position] in a short time if nothing is in the way.
     *
     * The way is the straight line between the two positions: a curve is driven in many short steps.
     */
    fun moveFreely(position: Position, seconds: Double): Position {
        val degrees = turn * Robot.ANGULAR_SPEED * seconds
        // A diagonal is not faster
        val speed = hypot(forward, left).coerceAtMost(1.0)
        // On a curve it is the direction in the middle of the step
        val direction = position.currentTiltAngle.degrees + degrees / 2 + 90 + Math.toDegrees(atan2(left, forward))
        return Position(
            position.currentCoordinates.atDistance(speed * Robot.SPEED * seconds, direction),
            position.currentTiltAngle.rotatedBy(degrees),
        )
    }
}
