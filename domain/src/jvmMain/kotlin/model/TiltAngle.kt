package model

/** Heading of the robot, counted counterclockwise from the Y axis. [degrees] is always in [0, 360). */
@ConsistentCopyVisibility
data class TiltAngle private constructor(val degrees: Double) {
    fun rotatedBy(degrees: Double) = ofDegrees(this.degrees + degrees)

    /** The shortest signed turn to [other], in [-180, 180). */
    fun turnTo(other: TiltAngle) = (other.degrees - degrees + 180).mod(360.0) - 180

    companion object {
        fun ofDegrees(degrees: Double): TiltAngle {
            val angle = degrees.mod(360.0)
            // A tiny negative angle is rounded up to 360. Adding zero turns -0.0 into 0.0.
            return TiltAngle(if (angle == 360.0) 0.0 else angle + 0.0)
        }
    }
}
