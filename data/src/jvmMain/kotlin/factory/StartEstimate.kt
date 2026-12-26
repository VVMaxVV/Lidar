package factory

import model.Cell
import model.TiltAngle
import kotlin.math.abs
import kotlin.math.sign

private const val NOWHERE = -1

/** How far everything is at least from the robot, which stands in [cell] and looks to [heading]. */
internal class StartEstimate(val cell: Cell, heading: TiltAngle) {
    /** What it costs to turn to each of the four headings. */
    val firstTurns = IntArray(HEADINGS) { turnCost(heading, it) }

    // The turns depend only on the side where the cell is: left, here or right, and below, here or above.
    private val turns = IntArray(3 * 3 * HEADINGS)

    init {
        for (sideX in -1..1) {
            for (sideY in -1..1) {
                val alongX = listOf(LEFT, NOWHERE, RIGHT)[sideX + 1]
                val alongY = listOf(DOWN, NOWHERE, UP)[sideY + 1]
                for (last in 0 until HEADINGS) {
                    turns[index(sideX, sideY, last)] = (0 until HEADINGS).minOf { first ->
                        firstTurns[first] + TURN_COST * getQuarterTurns(first, alongX, alongY, last)
                    }
                }
            }
        }
    }

    /** Never more than the cost to be in the cell and look to [last] there, and never falls faster than the way. */
    fun costTo(x: Int, y: Int, last: Int): Int {
        val dx = x - cell.x
        val dy = y - cell.y
        return abs(dx) + abs(dy) + turns[index(dx.sign, dy.sign, last)]
    }

    private fun index(sideX: Int, sideY: Int, last: Int) = ((sideX + 1) * 3 + sideY + 1) * HEADINGS + last

    /** Turns from [first] to [last], if the robot has to look [alongX] and [alongY] in between, in any order. */
    private fun getQuarterTurns(first: Int, alongX: Int, alongY: Int, last: Int): Int = when {
        alongX == NOWHERE && alongY == NOWHERE -> quarterTurns(first, last)
        alongX == NOWHERE -> quarterTurns(first, alongY) + quarterTurns(alongY, last)
        alongY == NOWHERE -> quarterTurns(first, alongX) + quarterTurns(alongX, last)
        else -> 1 + minOf(
            quarterTurns(first, alongX) + quarterTurns(alongY, last),
            quarterTurns(first, alongY) + quarterTurns(alongX, last),
        )
    }
}
