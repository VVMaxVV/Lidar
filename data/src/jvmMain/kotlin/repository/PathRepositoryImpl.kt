package repository

import exception.GoalTooFarException
import factory.PathFactories
import factory.PathPlanner
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import model.Area
import model.Cell
import model.ExploredCells
import model.Line
import model.PathAlgorithm
import model.Point
import model.Position
import model.Robot
import util.COORDINATE_TOLERANCE
import util.getDistance
import kotlin.math.roundToInt

/**
 * Detections closer than this to a known one are not stored. The clearance has room for the difference,
 * and a robot that touches a wall is still closer to a stored point than the steering allows on a curve.
 */
private const val DETECTION_SPACING = 0.04

/**
 * A planner with what it already knows about the map.
 *
 * @property seen how many of the obstacles the planner has got
 */
private class PlanningSession(val algorithm: PathAlgorithm, val goal: Cell, val planner: PathPlanner) {
    var seen = 0
}

internal class PathRepositoryImpl(
    private val pathFactories: PathFactories,
    private val searchDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : PathRepository {
    private var algorithm = PathAlgorithm.DEFAULT
    private var algorithmRevision = 0

    /** Points where an obstacle has been seen, by cell. The map itself has no fixed size. */
    private val obstacles = mutableMapOf<Cell, MutableList<Point>>()

    /** Only of the last search: until somebody needs the cells, they hold the memory of the search. */
    private val explored = MutableStateFlow<ExploredCells?>(null)

    /** Of the last search, or null while a search uses it. */
    private var session: PlanningSession? = null

    /** Another number after everything that makes the running searches out of date. */
    private var generation = 0

    override fun getAlgorithms(): Set<PathAlgorithm> = pathFactories.algorithms

    override fun getAlgorithm(): PathAlgorithm = algorithm

    override fun setAlgorithm(algorithm: PathAlgorithm) {
        require(algorithm in getAlgorithms()) { "$algorithm is not implemented" }
        if (algorithm == this.algorithm) return
        this.algorithm = algorithm
        algorithmRevision++
        dropSession()
    }

    override fun getAlgorithmRevision(): Int = algorithmRevision

    override suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean): List<Point> {
        val plannerFactory = pathFactories[algorithm]
        // Next to a wall the cell of the start can be occupied, or its centre can be behind the wall.
        val from = nearestFreeCell(start.currentCoordinates, isReachable) ?: return emptyList()
        // Next to a wall another cell can be the only one with a clear way to the goal.
        val to = nearestFreeCell(goal) { isFarEnough(it, goal) } ?: return emptyList()

        // The search area holds everything known plus a free border, which is enough to go around.
        val cells = obstacles.keys + from + to
        // Counted in Long: the goal may be anywhere in the Int range.
        val left = cells.minOf { it.x } - 1L
        val bottom = cells.minOf { it.y } - 1L
        val width = cells.maxOf { it.x } - left + 2
        val height = cells.maxOf { it.y } - bottom + 2
        val maxCells = plannerFactory.maxCells
        if (width > maxCells || height > maxCells || width * height > maxCells) {
            throw GoalTooFarException()
        }
        val area = Area(left.toInt(), bottom.toInt(), width.toInt(), height.toInt())
        // A cancelled search can still run when the next one starts, so a search has its planner for itself.
        val taken = session?.takeIf { it.algorithm == algorithm && it.goal == to }
            ?: PlanningSession(algorithm, to, plannerFactory.create(to))
        session = null
        val started = generation
        // The map only grows, and keeps the order in which the cells were added.
        val appeared = obstacles.keys.drop(taken.seen)
        taken.seen = obstacles.size

        // A cancelled search ends here, so it does not replace the cells and the planner of the next one.
        val search = withContext(searchDispatcher) {
            taken.planner.plan(from, start.currentTiltAngle, area, appeared)
        }
        // The search can be forgotten, the map cleared or another algorithm selected in the meantime.
        if (generation == started) {
            explored.value = search.explored
            session = taken
        }
        val path = search.path
        return if (path.isEmpty() || path.last() == goal) path else path + goal
    }

    override fun getExploredCells(): StateFlow<ExploredCells?> = explored

    override fun forgetSearch() {
        explored.value = null
        dropSession()
    }

    private fun dropSession() {
        session = null
        generation++
    }

    override fun getStartPoint(start: Point, isReachable: (Point) -> Boolean) =
        nearestFreeCell(start, isReachable)?.centre

    override suspend fun addObstacle(list: List<Point>) {
        list.forEach { point ->
            val known = obstacles.getOrPut(toCell(point)) { mutableListOf() }
            if (known.none { it.getDistance(point) < DETECTION_SPACING }) known.add(point)
        }
    }

    override suspend fun clearMemorySpace() {
        obstacles.clear()
        forgetSearch()
    }

    /** The free cell nearest to [point] among those around it whose centre is [suitable]. */
    private fun nearestFreeCell(point: Point, suitable: (Point) -> Boolean): Cell? {
        val own = toCell(point)
        val around = (own.x - 1..own.x + 1).flatMap { x -> (own.y - 1..own.y + 1).map { y -> Cell(x, y) } }
        // Between two cells rounding errors make either centre the nearest, so the own cell goes first.
        return (listOf(own) + around.sortedBy { it.centre.getDistance(point) })
            .firstOrNull { it !in obstacles && suitable(it.centre) }
    }

    override fun isWayClear(from: Point, to: Point): Boolean {
        val way = Line(from, to)
        return isFarEnough(from, to) && getCellsAlong(way).none { it in obstacles && it.isCrossedBy(way) }
    }

    override fun getClearance(from: Point, to: Point): Double {
        val way = Line(from, to)
        return getCellsAlong(way)
            .flatMap { obstacles[it].orEmpty() }
            .minOfOrNull { getDistance(it, way) }
            ?: Double.POSITIVE_INFINITY
    }

    private fun isFarEnough(from: Point, to: Point) = getClearance(from, to) >= Robot.CLEARANCE - COORDINATE_TOLERANCE

    /** All cells with a point that is not further from the way than the clearance. */
    private fun getCellsAlong(way: Line) = sequence {
        val (from, to) = listOf(way.startPoint, way.endPoint).sortedBy { it.x }
        val reach = 0.5 + Robot.CLEARANCE
        val slope = if (to.x > from.x) (to.y - from.y) / (to.x - from.x) else 0.0
        for (x in toIndex(from.x) - 1..toIndex(to.x) + 1) {
            // The part of the way that is near this column of cells
            val left = (x - reach).coerceIn(from.x, to.x)
            val right = (x + reach).coerceIn(from.x, to.x)
            val first = if (left == from.x) from.y else from.y + (left - from.x) * slope
            val last = if (right == to.x) to.y else from.y + (right - from.x) * slope
            for (y in toIndex(minOf(first, last)) - 1..toIndex(maxOf(first, last)) + 1) yield(Cell(x, y))
        }
    }

    /** The nearest grid cell. Obstacles and the search must round the same way. */
    private fun toCell(point: Point) = Cell(toIndex(point.x), toIndex(point.y))

    private fun toIndex(coordinate: Double) = (coordinate + COORDINATE_TOLERANCE).roundToInt()
}
