package model

/**
 * @param sectors parts of the field of view; the lidar measures one ray through the centre of each
 * @param horizontalFov field of view in degrees
 * @param maxRange the longest distance that can be measured
 */
data class LidarConfiguration(val sectors: Int, val horizontalFov: Double, val maxRange: Double) {
    /** Angle between two neighbouring sector borders. */
    val sectorAngle get() = horizontalFov / sectors

    init {
        require(sectors >= 1) { "At least one sector is needed, but there are $sectors" }
        require(horizontalFov > 0 && horizontalFov <= MAX_HORIZONTAL_FOV) { "Wrong field of view: $horizontalFov" }
        require(maxRange > 0 && maxRange.isFinite()) { "Wrong range: $maxRange" }
    }

    companion object {
        const val MAX_HORIZONTAL_FOV = 360.0
    }
}
