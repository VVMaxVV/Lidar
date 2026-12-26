package model

/** A rectangle of cells, [minX] and [minY] are the first ones in it. */
internal data class Area(val minX: Int, val minY: Int, val width: Int, val height: Int) {
    /** The last cells in it. */
    val maxX get() = minX + width - 1
    val maxY get() = minY + height - 1

    /** In Long, because the area around two others can be too large for an array. */
    val cells get() = width.toLong() * height

    fun contains(x: Int, y: Int) = x in minX..maxX && y in minY..maxY

    operator fun contains(other: Area) = contains(other.minX, other.minY) && contains(other.maxX, other.maxY)

    /** The smallest area that holds both. */
    operator fun plus(other: Area): Area {
        val left = minOf(minX, other.minX)
        val bottom = minOf(minY, other.minY)
        return Area(left, bottom, maxOf(maxX, other.maxX) - left + 1, maxOf(maxY, other.maxY) - bottom + 1)
    }

    /** The number of the cell: it grows by 1 along Y and by [height] along X, from 0. */
    fun toIndex(x: Int, y: Int) = (x - minX) * height + y - minY

    fun getX(index: Int) = minX + index / height

    fun getY(index: Int) = minY + index % height

    fun widenedBy(columns: Int, rows: Int) = Area(minX - columns, minY - rows, width + 2 * columns, height + 2 * rows)
}
