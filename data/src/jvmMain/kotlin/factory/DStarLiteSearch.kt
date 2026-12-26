package factory

import kotlinx.coroutines.ensureActive
import model.Area
import model.Cell
import model.ExploredCells
import model.Point
import java.util.BitSet
import kotlin.coroutines.CoroutineContext

/** The arrays are larger than the area by this part of it on each side, so that they do not grow with every cell. */
private const val SPARE_PART = 8

/** So many states are looked at between two checks whether the search is cancelled. */
private const val CANCELLATION_INTERVAL = 1024

/**
 * D* Lite (Koenig and Likhachev, 2002) with the same steps, turns and costs as [AStarPathFactory].
 *
 * It searches from the goal to the robot and remembers the cost from every state to the goal. After a change it
 * looks again only at the states whose cost is different now and matters for the path. In a state the robot can turn
 * to a heading beside, or go to the cell ahead.
 *
 * Because it starts at the goal, a detour close to the robot can make it look at nearly the whole area before it
 * reaches the robot, much more than A* does.
 */
internal class DStarLiteSearch(
    private val goal: Cell,
    area: Area,
    obstacles: List<Cell>,
    private var start: StartEstimate,
) {
    /** The search may go anywhere here. A larger one has the same paths, so it never gets smaller. */
    var area = area
        private set
    var memory = SearchMemory(area.withSpare())
        private set

    /** The keys in the queue were estimated from older starts. The new ones are raised by this to stay comparable. */
    private var raised = 0

    private val goalCell get() = memory.area.toIndex(goal.x, goal.y)
    private val startCell get() = memory.area.toIndex(start.cell.x, start.cell.y)

    init {
        for (x in area.minX..area.maxX) {
            for (y in area.minY..area.maxY) memory.isFree[memory.area.toIndex(x, y)] = true
        }
        obstacles.forEach { memory.isFree[memory.area.toIndex(it.x, it.y)] = false }
        for (heading in 0 until HEADINGS) {
            memory.nextCost[goalCell * HEADINGS + heading] = 0
            update(goalCell * HEADINGS + heading)
        }
    }

    fun moveStart(next: StartEstimate) {
        // No estimate from the new start is lower than the one from the old start by more than this.
        val shift = (0 until HEADINGS).maxOf { start.costTo(next.cell.x, next.cell.y, it) - next.firstTurns[it] }
        raised += maxOf(shift, 0)
        start = next
    }

    /** The new cells are free, so there can be ways through them. */
    fun widen(wider: Area) {
        val old = area
        if (wider == old) return
        // The edge of the memory has to stay outside.
        if (wider.widenedBy(1, 1) !in memory.area) memory = memory.copyTo(wider.withSpare() + memory.area)
        for (x in wider.minX..wider.maxX) {
            for (y in wider.minY..wider.maxY) {
                if (!old.contains(x, y)) memory.isFree[memory.area.toIndex(x, y)] = true
            }
        }
        area = wider
        // Only the ways back into the old cells have a cost yet, the search finds out the others.
        for (x in old.minX..old.maxX) {
            open(x, old.minY - 1, UP)
            open(x, old.maxY + 1, DOWN)
        }
        for (y in old.minY..old.maxY) {
            open(old.minX - 1, y, RIGHT)
            open(old.maxX + 1, y, LEFT)
        }
    }

    private fun open(x: Int, y: Int, heading: Int) {
        val cell = memory.area.toIndex(x, y)
        if (!memory.isFree[cell]) return
        val state = cell * HEADINGS + heading
        memory.nextCost[state] = findNextCost(state)
        update(state)
    }

    fun block(cells: List<Cell>) = cells.forEach { obstacle ->
        val cell = memory.area.toIndex(obstacle.x, obstacle.y)
        memory.isFree[cell] = false
        for (heading in 0 until HEADINGS) {
            val state = cell * HEADINGS + heading
            val oldCost = memory.cost[state]
            memory.cost[state] = NO_WAY
            memory.nextCost[state] = NO_WAY
            memory.queue.remove(state)
            val behind = memory.behind(cell, heading)
            if (oldCost < NO_WAY && memory.isFree[behind]) raise(behind * HEADINGS + heading, oldCost + 1)
        }
    }

    /**
     * Finds the costs that matter for the path.
     *
     * @return the cells where a cost has changed
     */
    fun search(context: CoroutineContext): ExploredCells {
        val queue = memory.queue
        val changed = BitSet()
        var looks = 0
        while (!queue.isEmpty()) {
            // Without a way yet the whole queue is looked at, no key is so large.
            val best = getStartCost()
            if (!queue.isTopLess(best + raised, best)) break
            if (++looks % CANCELLATION_INTERVAL == 0) context.ensureActive()

            val state = queue.top
            val second = getSecondKey(state)
            val first = getFirstKey(state, second)
            if (queue.isTopLess(first, second)) {
                // It was estimated from an older start.
                queue.put(state, first, second)
                continue
            }
            changed.set(state / HEADINGS)
            look(state)
        }
        // The next search can move the memory, so the cells have their own numbers here.
        val numbers = memory.area
        return ExploredCells {
            changed.stream().mapToObj { Point(numbers.getX(it), numbers.getY(it)) }.toList()
        }
    }

    /** Takes over the new cost of the state, and tells it to the states before it. */
    private fun look(state: Int) {
        val oldCost = memory.cost[state]
        val newCost = memory.nextCost[state]
        val isCheaper = newCost < oldCost
        // A higher cost can depend on itself, so the state is looked at once more after the others know.
        memory.cost[state] = if (isCheaper) newCost else NO_WAY
        update(state)

        val cell = state / HEADINGS
        val heading = state % HEADINGS

        fun tell(previous: Int, way: Int) {
            if (isCheaper) lower(previous, newCost + way) else raise(previous, oldCost + way)
        }

        tell(cell * HEADINGS + (heading + 1) % HEADINGS, TURN_COST)
        tell(cell * HEADINGS + (heading + HEADINGS - 1) % HEADINGS, TURN_COST)
        val behind = memory.behind(cell, heading)
        if (memory.isFree[behind]) tell(behind * HEADINGS + heading, 1)
    }

    /** There is a way from the state that costs [newCost]. */
    private fun lower(state: Int, newCost: Int) {
        if (newCost >= memory.nextCost[state]) return
        memory.nextCost[state] = newCost
        update(state)
    }

    /** The way from the state that did cost [oldCost] is more expensive now. */
    private fun raise(state: Int, oldCost: Int) {
        if (memory.nextCost[state] != oldCost || state / HEADINGS == goalCell) return
        memory.nextCost[state] = findNextCost(state)
        update(state)
    }

    private fun findNextCost(state: Int): Int {
        val cell = state / HEADINGS
        val heading = state % HEADINGS
        val cost = memory.cost
        val left = cost[cell * HEADINGS + (heading + 1) % HEADINGS]
        val right = cost[cell * HEADINGS + (heading + HEADINGS - 1) % HEADINGS]
        val ahead = memory.ahead(cell, heading)
        val step = if (memory.isFree[ahead]) cost[ahead * HEADINGS + heading] else NO_WAY
        return minOf(minOf(left, right) + TURN_COST, step + 1, NO_WAY)
    }

    private fun update(state: Int) {
        if (memory.cost[state] == memory.nextCost[state]) {
            memory.queue.remove(state)
        } else {
            val second = getSecondKey(state)
            memory.queue.put(state, getFirstKey(state, second), second)
        }
    }

    private fun getSecondKey(state: Int) = minOf(memory.cost[state], memory.nextCost[state])

    private fun getFirstKey(state: Int, secondKey: Int): Int {
        val cell = state / HEADINGS
        val estimate = start.costTo(memory.area.getX(cell), memory.area.getY(cell), state % HEADINGS)
        return secondKey + estimate + raised
    }

    /** The cost of the way from the robot to the goal: it turns from any heading, and always goes a step after that. */
    private fun getStartCost(): Int {
        val cell = startCell
        var best = NO_WAY
        for (heading in 0 until HEADINGS) best = minOf(best, getCostThrough(cell, heading, start.firstTurns[heading]))
        return best
    }

    private fun getCostThrough(cell: Int, heading: Int, turn: Int): Int {
        val ahead = memory.ahead(cell, heading)
        return if (memory.isFree[ahead]) minOf(memory.cost[ahead * HEADINGS + heading] + 1 + turn, NO_WAY) else NO_WAY
    }

    /** The cheapest path after a [search], or an empty list if there is no way. */
    fun getPath(): List<Point> {
        var left = getStartCost()
        if (left == NO_WAY) return emptyList()
        val path = mutableListOf(start.cell.centre)
        var cell = startCell
        var heading: Int? = null
        while (cell != goalCell) {
            val last = heading
            fun turn(next: Int) = if (last == null) start.firstTurns[next] else quarterTurns(last, next) * TURN_COST
            val ways = (0 until HEADINGS).filter { getCostThrough(cell, it, turn(it)) == left }
            // If nothing is cheaper, the robot goes straight on. Every step makes the rest cheaper, so this ends.
            val next = if (last in ways) last!! else checkNotNull(ways.firstOrNull()) { "No way costs $left" }
            left -= turn(next) + 1
            cell = memory.ahead(cell, next)
            heading = next
            path.add(Point(memory.area.getX(cell), memory.area.getY(cell)))
        }
        return path
    }

    private fun Area.withSpare() = widenedBy(1 + width / SPARE_PART, 1 + height / SPARE_PART)
}
