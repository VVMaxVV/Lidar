package repository

import factory.PathFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import model.GridSpace
import model.Point
import util.COORDINATE_TOLERANCE
import kotlin.math.roundToInt

private data class Cell(val x: Int, val y: Int)

internal class PathRepositoryImpl(private val pathFactory: PathFactory) :
    PathRepository,
    GoalPointRepository {
    /** Cells where an obstacle has been seen. The map itself has no fixed size. */
    private val obstacles = mutableSetOf<Cell>()

    private val goalPoint = MutableStateFlow<Point?>(null)

    override suspend fun getPath(start: Point, goal: Point): List<Point> {
        val from = toCell(start)
        val to = toCell(goal)

        // The search area holds everything known plus a free border, which is enough to go around.
        val cells = obstacles + from + to
        // Counted in Long: the goal may be anywhere in the Int range.
        val left = cells.minOf { it.x } - 1L
        val bottom = cells.minOf { it.y } - 1L
        val width = cells.maxOf { it.x } - left + 2
        val height = cells.maxOf { it.y } - bottom + 2
        if (width > PathFactory.MAX_CELLS || height > PathFactory.MAX_CELLS || width * height > PathFactory.MAX_CELLS) {
            return emptyList()
        }
        val minX = left.toInt()
        val minY = bottom.toInt()

        // The grid is a copy, because new obstacles can arrive while the search runs.
        val grid = Array(width.toInt()) { BooleanArray(height.toInt()) { true } }
        obstacles.forEach { grid[it.x - minX][it.y - minY] = false }

        return withContext(Dispatchers.Default) {
            pathFactory.get(
                start = Point(from.x - minX, from.y - minY),
                goal = Point(to.x - minX, to.y - minY),
                space = GridSpace(grid),
            ).map { it.movedBy(minX.toDouble(), minY.toDouble()) }
        }
    }

    override suspend fun addObstacle(list: List<Point>) {
        list.forEach { obstacles.add(toCell(it)) }
    }

    override suspend fun clearMemorySpace() {
        obstacles.clear()
    }

    override fun setGoalPoint(goal: Point) {
        goalPoint.value = goal
    }

    override fun getGoalPoint(): StateFlow<Point?> = goalPoint

    /** The nearest grid cell. Obstacles and the search must round the same way. */
    private fun toCell(point: Point) = Cell(toIndex(point.x), toIndex(point.y))

    private fun toIndex(coordinate: Double) = (coordinate + COORDINATE_TOLERANCE).roundToInt()
}
