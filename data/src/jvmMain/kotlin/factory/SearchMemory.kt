package factory

import model.Area

/** More than any path can cost, with room to add a few steps and what the keys have been raised by. */
internal const val NO_WAY = Int.MAX_VALUE / 2

/**
 * What D* Lite remembers about the cells of [area].
 *
 * A cell is its index in the area. A state is a cell with the heading of the robot in it: cell * 4 + heading.
 */
internal class SearchMemory(val area: Area) {
    /** Cells where the robot may go. Those at the edge are never free, so all neighbours of a free cell are here. */
    val isFree = BooleanArray(area.width * area.height)

    /** The cost of the way from the state to the goal when the search looked at the state last. */
    val cost = IntArray(isFree.size * HEADINGS) { NO_WAY }

    /** The same through the best of the next states, with the costs that they have now. */
    val nextCost = IntArray(cost.size) { NO_WAY }

    /** The states whose two costs are different. */
    val queue = StateQueue(cost.size)

    /** The cell in front of the robot that looks to [heading]. */
    fun ahead(cell: Int, heading: Int) = cell + STEP_X[heading] * area.height + STEP_Y[heading]

    /** The cell from which the robot that looks to [heading] comes. */
    fun behind(cell: Int, heading: Int) = cell - STEP_X[heading] * area.height - STEP_Y[heading]

    fun copyTo(larger: Area): SearchMemory {
        val copy = SearchMemory(larger)
        for (x in area.minX..area.maxX) {
            val from = area.toIndex(x, area.minY)
            val until = from + area.height
            val to = larger.toIndex(x, area.minY)
            isFree.copyInto(copy.isFree, to, from, until)
            cost.copyInto(copy.cost, to * HEADINGS, from * HEADINGS, until * HEADINGS)
            nextCost.copyInto(copy.nextCost, to * HEADINGS, from * HEADINGS, until * HEADINGS)
        }
        queue.forEach { state, first, second ->
            val cell = state / HEADINGS
            val sameCell = larger.toIndex(area.getX(cell), area.getY(cell))
            copy.queue.put(sameCell * HEADINGS + state % HEADINGS, first, second)
        }
        return copy
    }
}
