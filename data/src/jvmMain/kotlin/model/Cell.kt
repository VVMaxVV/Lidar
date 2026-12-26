package model

import util.COORDINATE_TOLERANCE
import kotlin.math.abs

/** A cell of the map, 1x1 around a point with whole coordinates. */
internal data class Cell(val x: Int, val y: Int) {
    val centre get() = Point(x, y)

    /** Whether a part of the way is inside the cell. A way along the border is outside. */
    fun isCrossedBy(way: Line): Boolean {
        val (first, last) = getPartWithin(way.startPoint.x, way.endPoint.x, x)
        val (firstByY, lastByY) = getPartWithin(way.startPoint.y, way.endPoint.y, y)
        return minOf(last, lastByY) - maxOf(first, firstByY) > COORDINATE_TOLERANCE
    }

    /** The shares of the way where its coordinate is within the cell around [centre], reversed if there are none. */
    private fun getPartWithin(start: Double, end: Double, centre: Int): Pair<Double, Double> {
        val delta = end - start
        if (abs(delta) < COORDINATE_TOLERANCE) {
            return if (abs(start - centre) < 0.5 - COORDINATE_TOLERANCE) 0.0 to 1.0 else 1.0 to 0.0
        }
        val first = (centre - 0.5 - start) / delta
        val second = (centre + 0.5 - start) / delta
        return maxOf(minOf(first, second), 0.0) to minOf(maxOf(first, second), 1.0)
    }
}
