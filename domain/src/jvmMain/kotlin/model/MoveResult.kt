package model

/**
 * What came out of one step of a movement.
 *
 * @param distance how far the robot has moved
 * @param contact the point of the wall that has stopped it, or null if nothing was in the way
 */
data class MoveResult(val distance: Double, val contact: Point?)
