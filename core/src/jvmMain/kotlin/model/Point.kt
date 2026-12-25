package model

import util.CHUNK_SIZE
import util.COORDINATE_TOLERANCE
import util.getX
import util.getY
import kotlin.math.abs
import kotlin.math.sqrt

data class Point(val x: Double, val y: Double) {
    constructor(x: Int, y: Int) : this(x.toDouble(), y.toDouble())

    fun movedBy(dx: Double, dy: Double) = Point(x + dx, y + dy)

    /** The point [distance] away in the direction [degrees], counted counterclockwise from the X axis. */
    fun atDistance(distance: Double, degrees: Double) = Point(getX(distance, degrees, x), getY(distance, degrees, y))

    fun getDistance(point: Point): Double {
        val dx = point.x - x
        val dy = point.y - y
        return sqrt(dx * dx + dy * dy)
    }

    fun getChunk() = Chunk(getChunkIndex(x), getChunkIndex(y))

    /** A border between two chunks belongs to the one further from zero. */
    private fun getChunkIndex(coordinate: Double): Int {
        val index = ((abs(coordinate) + CHUNK_SIZE / 2 + COORDINATE_TOLERANCE) / CHUNK_SIZE).toInt()
        return if (coordinate < 0) -index else index
    }
}
