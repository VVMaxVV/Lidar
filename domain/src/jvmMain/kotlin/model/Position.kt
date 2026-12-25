package model

data class Position(val currentCoordinates: Point, val currentTiltAngle: TiltAngle) {
    fun rotatedBy(degrees: Double) = copy(currentTiltAngle = currentTiltAngle.rotatedBy(degrees))

    fun movedTo(point: Point) = copy(currentCoordinates = point)
}
