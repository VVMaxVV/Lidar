package factory

import kotlinx.coroutines.currentCoroutineContext
import model.Area
import model.Cell
import model.ExploredCells
import model.TiltAngle

/** The same as A* can search, so that the farthest goal does not depend on the algorithm. */
private const val MAX_CELLS = (1L shl 20) - 1

/**
 * Repairs the last search instead of a new one, see [DStarLiteSearch]. The path costs the same as the one of A*,
 * but it can be another one.
 *
 * The explored cells are those that the last call has looked at, so there can be none.
 *
 * @param maxCells rather than to remember a larger area it begins from the beginning
 */
internal class DStarLitePlanner(private val goal: Cell, private val maxCells: Long = MAX_CELLS) : PathPlanner {
    private val obstacles = mutableListOf<Cell>()

    /** What is known since the last call. */
    var search: DStarLiteSearch? = null
        private set

    override suspend fun plan(start: Cell, heading: TiltAngle, area: Area, appeared: List<Cell>): PathSearch {
        obstacles += appeared
        val estimate = StartEstimate(start, heading)
        val known = search?.takeIf { (it.area + area).cells <= maxCells }
        known?.run {
            moveStart(estimate)
            widen(this.area + area)
            block(appeared)
        }
        val search = known ?: DStarLiteSearch(goal, area, obstacles, estimate).also { search = it }
        if (start == goal) return PathSearch(listOf(goal.centre), ExploredCells { emptyList() })
        val explored = search.search(currentCoroutineContext())
        return PathSearch(search.getPath(), explored)
    }
}

internal class DStarLitePlannerFactory : PathPlannerFactory {
    override val maxCells = MAX_CELLS

    override fun create(goal: Cell) = DStarLitePlanner(goal)
}
