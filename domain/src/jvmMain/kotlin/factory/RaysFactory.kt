package factory

import model.Point
import model.Position
import model.Ray
import model.TiltAngle

internal class RaysFactory {
    /** [count] rays spread evenly over [fov] degrees, the first and the last one on its edges. */
    fun get(
        count: Int,
        fov: Double,
        length: Double,
        position: Position = Position(Point(0, 0), TiltAngle.ofDegrees(0.0)),
    ): List<Ray> {
        val straightAhead = 90 + position.currentTiltAngle.degrees
        val start = position.currentCoordinates
        // A single ray has no neighbours to space it from, so it looks straight ahead.
        if (count == 1) return listOf(Ray(start, start.atDistance(length, straightAhead)))

        val step = fov / (count - 1)
        return List(count) { Ray(start, start.atDistance(length, straightAhead - fov / 2 + step * it)) }
    }
}
