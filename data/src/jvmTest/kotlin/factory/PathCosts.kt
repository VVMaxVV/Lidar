package factory

import model.Cell
import model.Point
import model.TiltAngle
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

private fun headings(path: List<Point>) =
    path.zipWithNext { a, b -> TiltAngle.ofDegrees(Math.toDegrees(atan2(b.y - a.y, b.x - a.x)) - 90) }

/** Quarter turns on the way, the one at the start included. */
internal fun turns(path: List<Point>, heading: Double = 0.0): Int =
    (listOf(TiltAngle.ofDegrees(heading)) + headings(path)).zipWithNext { a, b ->
        val degrees = abs(a.degrees - b.degrees)
        (minOf(degrees, 360 - degrees) / 90).roundToInt()
    }.sum()

/** Steps and turns of the path, or null if there is none. The robot can look anywhere at the start. */
internal fun cost(path: List<Point>, heading: TiltAngle): Int? {
    val headings = headings(path)
    val first = headings.firstOrNull() ?: return if (path.isEmpty()) null else 0
    return turnCost(heading, (first.degrees / 90).roundToInt() % 4) + turns(path, first.degrees) * TURN_COST +
        path.size - 1
}

/** Steps and turns of the cheapest path, or null if there is none. */
internal fun cheapest(start: Cell, goal: Cell, heading: Int, isFree: (x: Int, y: Int) -> Boolean): Int? {
    val costs = cheapestCosts(start, heading, isFree)
    return (0..3).mapNotNull { costs[goal to it] }.minOrNull()
}

/** Steps and turns to every cell and heading, found by trying everything until nothing gets cheaper. */
internal fun cheapestCosts(start: Cell, heading: Int, isFree: (x: Int, y: Int) -> Boolean): Map<Pair<Cell, Int>, Int> {
    val steps = listOf(0 to 1, -1 to 0, 0 to -1, 1 to 0)
    val best = mutableMapOf((start to heading) to 0)
    var changed = true
    while (changed) {
        changed = false
        for ((state, cost) in best.toMap()) {
            val (cell, direction) = state
            val ahead = Cell(cell.x + steps[direction].first, cell.y + steps[direction].second)
            val next = listOf(
                (cell to (direction + 1) % 4) to cost + TURN_COST,
                (cell to (direction + 3) % 4) to cost + TURN_COST,
                (ahead to direction) to cost + 1,
            )
            next.filter { (to, _) -> to.first == cell || isFree(to.first.x, to.first.y) }
                .filter { (to, newCost) -> newCost < (best[to] ?: Int.MAX_VALUE) }
                .forEach { (to, newCost) ->
                    best[to] = newCost
                    changed = true
                }
        }
    }
    return best
}
