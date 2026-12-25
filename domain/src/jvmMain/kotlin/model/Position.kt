package model

class Position(val currentCoordinates: Point, val currentTiltAngle: TiltAngle) {
    fun rotateOnXPlane(angle: Float): Position {
        return Position(currentCoordinates, currentTiltAngle.rotateOnXPlane(angle))
    }

    fun setCoordinate(point: Point): Position {
        return Position(point.copy(), currentTiltAngle)
    }
}
