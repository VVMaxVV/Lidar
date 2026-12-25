package model

import kotlin.math.atan2

data class Position(val currentCoordinates: Point, val currentTiltAngle: TiltAngle) {
    fun rotatedBy(degrees: Double) = copy(currentTiltAngle = currentTiltAngle.rotatedBy(degrees))

    fun movedTo(point: Point) = copy(currentCoordinates = point)

    /** The shortest signed turn that makes the robot look at [point]. */
    fun turnTo(point: Point) = currentTiltAngle.turnTo(currentCoordinates.headingTo(point))
}

/** The heading of a robot that looks from this point to [other]. */
fun Point.headingTo(other: Point) = TiltAngle.ofDegrees(Math.toDegrees(atan2(other.y - y, other.x - x)) - 90)
