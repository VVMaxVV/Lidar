package model

/** Cells of the map that the robot knows about; `true` means free. */
internal class GridSpace(private val grid: Array<BooleanArray>) {
    val width = grid.size
    val height = grid.firstOrNull()?.size ?: 0

    fun contains(x: Int, y: Int) = x in 0 until width && y in 0 until height

    fun isFree(x: Int, y: Int) = contains(x, y) && grid[x][y]
}
