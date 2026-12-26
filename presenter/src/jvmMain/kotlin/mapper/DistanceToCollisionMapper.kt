package mapper

import model.LidarConfiguration
import model.Line
import model.Measurement
import model.Point
import model.Ray
import model.sealedClass.DistanceToCollision

/** Turns measured distances into the picture of the sensor, which is at (0, 0) and looks up. */
internal class DistanceToCollisionMapper {
    /** One segment across its sector for every obstacle within the range of the [view]. */
    fun toLinesOnView(distances: List<DistanceToCollision>, view: LidarConfiguration): List<Line> =
        distances.mapIndexedNotNull { sector, measured ->
            (measured as? DistanceToCollision.WithinMeasurement)?.distance?.takeIf { it < view.maxRange }?.let {
                Line(view.onBorder(sector + 1, it), view.onBorder(sector, it))
            }
        }

    /**
     * The outline of what the lidar sees in the [view], without the sensor itself: for every sector the points
     * on its two borders where the ray ends.
     */
    fun toSeenArea(measurements: List<Measurement>, view: LidarConfiguration): List<Point> =
        measurements.flatMapIndexed { sector, (ray, hit) ->
            val distance = ray.start.getDistance(hit ?: ray.end).coerceAtMost(view.maxRange)
            listOf(view.onBorder(sector, distance), view.onBorder(sector + 1, distance))
        }

    /** Every border of the sectors ends where the further one of its two sectors does. */
    fun cutAtSeenArea(borders: List<Ray>, seenArea: List<Point>): List<Ray> {
        // The view has just changed and there is no scan for it yet
        if (seenArea.size != 2 * (borders.size - 1)) return borders
        return borders.mapIndexed { index, border ->
            val ends = listOfNotNull(seenArea.getOrNull(2 * index - 1), seenArea.getOrNull(2 * index))
            border.copy(end = ends.maxBy(border.start::getDistance))
        }
    }

    /** The point on the border of a sector, the borders are counted from the right. */
    private fun LidarConfiguration.onBorder(index: Int, distance: Double) =
        Point(0, 0).atDistance(distance, 90 - horizontalFov / 2 + sectorAngle * index)
}
