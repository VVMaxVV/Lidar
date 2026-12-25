package mapper

import model.LidarConfiguration
import model.Line
import model.Point
import model.sealedClass.DistanceToCollision

internal class DistanceToCollisionMapper {
    /** One segment across its sector for every obstacle within the range of the [view]. */
    fun toLinesOnView(distances: List<DistanceToCollision>, view: LidarConfiguration): List<Line> {
        val sensor = Point(0, 0)
        val firstBorder = 90 - view.horizontalFov / 2
        return distances.mapIndexedNotNull { sector, measured ->
            (measured as? DistanceToCollision.WithinMeasurement)?.distance?.takeIf { it < view.maxRange }?.let {
                Line(
                    sensor.atDistance(it, firstBorder + view.sectorAngle * (sector + 1)),
                    sensor.atDistance(it, firstBorder + view.sectorAngle * sector),
                )
            }
        }
    }
}
