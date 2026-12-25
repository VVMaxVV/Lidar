package repository

import factory.PathFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import model.GridSpace
import model.Line
import model.Point
import model.Position
import model.Robot
import util.COORDINATE_TOLERANCE
import util.getDistance
import kotlin.math.roundToInt

/** Distance that planned ways keep from everything seen: a detection makes the whole cell around it a wall. */
private const val CLEARANCE = 0.5

/** Detections closer than this to a known one are not stored. The clearance has room for the difference. */
private const val DETECTION_SPACING = CLEARANCE - Robot.RADIUS

private data class Cell(val x: Int, val y: Int) {
    val centre get() = Point(x, y)
}

internal class PathRepositoryImpl(private val pathFactory: PathFactory) : PathRepository {
    /** Points where an obstacle has been seen, by cell. The map itself has no fixed size. */
    private val obstacles = mutableMapOf<Cell, MutableList<Point>>()

    override suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean): List<Point> {
        // Next to a wall the cell of the start can be occupied, or its centre can be behind the wall.
        val from = nearestFreeCell(start.currentCoordinates, isReachable) ?: return emptyList()
        val goalCell = toCell(goal)
        // Next to a wall the cell of the goal can be occupied, although the robot fits there.
        val isGoalBesideWall = goalCell in obstacles
        val to = if (isGoalBesideWall) {
            nearestFreeCell(goal) { isWayClear(it, goal) } ?: return emptyList()
        } else {
            goalCell
        }

        // The search area holds everything known plus a free border, which is enough to go around.
        val cells = obstacles.keys + from + to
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
        obstacles.keys.forEach { grid[it.x - minX][it.y - minY] = false }

        val path = withContext(Dispatchers.Default) {
            pathFactory.get(
                start = Point(from.x - minX, from.y - minY),
                goal = Point(to.x - minX, to.y - minY),
                space = GridSpace(grid),
                heading = start.currentTiltAngle,
            ).map { it.movedBy(minX.toDouble(), minY.toDouble()) }
        }
        return if (isGoalBesideWall && path.isNotEmpty()) path + goal else path
    }

    override suspend fun addObstacle(list: List<Point>) {
        list.forEach { point ->
            val known = obstacles.getOrPut(toCell(point)) { mutableListOf() }
            if (known.none { it.getDistance(point) < DETECTION_SPACING }) known.add(point)
        }
    }

    override suspend fun clearMemorySpace() {
        obstacles.clear()
    }

    /** The free cell nearest to [point] among those around it whose centre is [suitable]. */
    private fun nearestFreeCell(point: Point, suitable: (Point) -> Boolean): Cell? {
        val own = toCell(point)
        val around = (own.x - 1..own.x + 1).flatMap { x -> (own.y - 1..own.y + 1).map { y -> Cell(x, y) } }
        // Between two cells rounding errors make either centre the nearest, so the own cell goes first.
        return (listOf(own) + around.sortedBy { it.centre.getDistance(point) })
            .firstOrNull { it !in obstacles && suitable(it.centre) }
    }

    /** Whether nothing seen is too close to the straight way between two points. */
    private fun isWayClear(from: Point, to: Point): Boolean {
        val way = Line(from, to)
        val start = toCell(from)
        val end = toCell(to)
        for (x in minOf(start.x, end.x) - 1..maxOf(start.x, end.x) + 1) {
            for (y in minOf(start.y, end.y) - 1..maxOf(start.y, end.y) + 1) {
                val seen = obstacles[Cell(x, y)] ?: continue
                if (seen.any { getDistance(it, way) < CLEARANCE - COORDINATE_TOLERANCE }) return false
            }
        }
        return true
    }

    /** The nearest grid cell. Obstacles and the search must round the same way. */
    private fun toCell(point: Point) = Cell(toIndex(point.x), toIndex(point.y))

    private fun toIndex(coordinate: Double) = (coordinate + COORDINATE_TOLERANCE).roundToInt()
}
