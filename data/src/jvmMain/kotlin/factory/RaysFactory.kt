package factory

import model.Point
import model.Position
import model.Ray
import model.RayTracingConfiguration
import model.TiltAngle

internal class RaysFactory {
    fun get(
        rayTracingConfiguration: RayTracingConfiguration,
        currentPosition: Position = Position(Point(0, 0), TiltAngle.ofDegrees(0.0)),
    ): List<Ray> {
        val count = rayTracingConfiguration.numbersOfRay
        // A single ray has no neighbours to space it from, so it looks straight ahead.
        val fov = if (count == 1) 0.0 else rayTracingConfiguration.horizontalFov
        val step = if (count == 1) 0.0 else fov / (count - 1)
        val firstAngle = 90 - fov / 2 + currentPosition.currentTiltAngle.degrees
        val start = currentPosition.currentCoordinates
        return List(count) { Ray(start, start.atDistance(rayTracingConfiguration.maxLength, firstAngle + step * it)) }
    }
}
