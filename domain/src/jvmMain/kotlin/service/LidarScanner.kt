package service

import factory.RaysFactory
import model.AABBBox
import model.LidarConfiguration
import model.Line
import model.Measurement
import model.Position
import model.Ray
import model.ScanResult
import model.sealedClass.DistanceToCollision
import util.getPointIntersectionOfLines

/** The lidar simulation. The result depends only on the arguments. */
internal class LidarScanner(private val raysFactory: RaysFactory) {
    /** @param wallsWithin finds the walls in the area that the rays can reach */
    fun scan(position: Position, configuration: LidarConfiguration, wallsWithin: (AABBBox) -> List<Line>): ScanResult {
        // One ray is measured through each sector centre.
        val rays = raysFactory.get(
            configuration.sectors,
            configuration.horizontalFov - configuration.sectorAngle,
            configuration.maxRange,
            position,
        )
        // The box holds every ray in full, so no wall that a ray can reach is left out.
        val walls = wallsWithin(AABBBox.around(rays.map { it.end } + position.currentCoordinates))
        return ScanResult(rays.map { measure(it, walls) }, position, configuration)
    }

    private fun measure(ray: Ray, walls: List<Line>): Measurement {
        val hit = walls.mapNotNull { getPointIntersectionOfLines(ray, it) }.minByOrNull { ray.start.getDistance(it) }
        // The ray ends at the maximum range, so every hit is within it
        val distance = hit?.let { DistanceToCollision.WithinMeasurement(ray.start.getDistance(it)) }
        return Measurement(ray, hit, distance ?: DistanceToCollision.OutOfBound)
    }
}
