package model

class Position(val currentCoordinates: Point, val currentTiltAngle: TiltAngle) {
    fun rotateOnXPlane(angle: Float): Position = Position(currentCoordinates, currentTiltAngle.rotateOnXPlane(angle))

    fun setCoordinate(point: Point): Position = Position(point.copy(), currentTiltAngle)
}
