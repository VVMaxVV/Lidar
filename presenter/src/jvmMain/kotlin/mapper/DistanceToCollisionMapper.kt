package mapper

import model.Line
import model.Point
import model.RayTracingConfiguration
import model.sealedClass.DistanceToCollision

internal class DistanceToCollisionMapper {
    /** One segment across its sector for every obstacle within [maxLengthVisibility]. */
    fun toLinesOnView(
        distanceToCollisionList: List<DistanceToCollision>,
        maxLengthVisibility: Double,
        rayTracingConfiguration: RayTracingConfiguration,
    ): List<Line> {
        val sensor = Point(0, 0)
        val firstBorder = 90 - rayTracingConfiguration.horizontalFov / 2
        val sectorAngle = rayTracingConfiguration.horizontalFov / (rayTracingConfiguration.numbersOfRay - 1)
        return distanceToCollisionList.mapIndexedNotNull { index, measured ->
            (measured as? DistanceToCollision.WithinMeasurement)
                ?.distance
                ?.takeIf { it < maxLengthVisibility }
                ?.let {
                    Line(
                        sensor.atDistance(it, firstBorder + sectorAngle * (index + 1)),
                        sensor.atDistance(it, firstBorder + sectorAngle * index),
                    )
                }
        }
    }
}
