package model

import util.CHUNK_SIZE
import kotlin.math.ceil

/** Parameters closer than this are the same point, such as an exact crossing of a chunk corner. */
private const val SAME_POINT = 1e-9

data class Line(val startPoint: Point, val endPoint: Point) {
    /** Chunks the line goes through, in order from [startPoint] to [endPoint]. */
    fun getListChunksForLine(): List<Chunk> {
        val startX = startPoint.x.toDouble()
        val startY = startPoint.y.toDouble()
        val dx = endPoint.x.toDouble() - startX
        val dy = endPoint.y.toDouble() - startY

        // The line is cut at every chunk border; each piece lies inside one chunk.
        val cuts = (listOf(0.0, 1.0) + borderCrossings(startX, dx) + borderCrossings(startY, dy)).sorted()
        val inside = cuts.zipWithNext()
            .filter { (from, to) -> to - from > SAME_POINT }
            .map { (from, to) ->
                val middle = (from + to) / 2
                Point(startX + dx * middle, startY + dy * middle).getChunk()
            }
        return (listOf(startPoint.getChunk()) + inside + endPoint.getChunk()).distinct()
    }

    /** Values of the line parameter in 0..1 where one coordinate crosses a chunk border. */
    private fun borderCrossings(start: Double, delta: Double): List<Double> {
        if (delta == 0.0) return emptyList()
        val low = minOf(start, start + delta)
        val high = maxOf(start, start + delta)
        val firstBorder = ceil((low - CHUNK_SIZE / 2) / CHUNK_SIZE) * CHUNK_SIZE + CHUNK_SIZE / 2
        return generateSequence(firstBorder) { it + CHUNK_SIZE }
            .takeWhile { it <= high }
            .map { (it - start) / delta }
            .toList()
    }
}
