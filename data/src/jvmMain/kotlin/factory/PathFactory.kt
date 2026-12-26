package factory

import model.ExploredCells
import model.GridSpace
import model.Point
import model.TiltAngle
import java.util.BitSet
import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A turn by 90 degrees costs as much as this many steps.
 *
 * Measured on random drives, although the driven way is smoothed: trips take the same time with 7 and more,
 * and up to 2% longer with less.
 */
internal const val TURN_COST = 9

/** More than any path can cost, with room to add turns. */
private const val NOT_VISITED = Int.MAX_VALUE / 2
private const val NO_PARENT: Byte = -1

/** Up, left, down, right: the heading of the robot in quarter turns. */
private const val HEADINGS = 4
private val STEP_X = intArrayOf(0, -1, 0, 1)
private val STEP_Y = intArrayOf(1, 0, -1, 0)

// A queue entry holds the total estimate, the distance left and the state, from high to low bits.
private const val CELL_BITS = 20
private const val STATE_BITS = CELL_BITS + 2
private const val STATE_MASK = (1L shl STATE_BITS) - 1
private const val LEFT_BITS = 18
private const val MAX_LEFT = (1 shl LEFT_BITS) - 1

/**
 * A* over a grid with four-way movement, where turns cost time too.
 *
 * A state is a cell together with the heading in which the robot came: (x * height + y) * 4 + heading.
 */
internal class PathFactory {
    companion object {
        /** The largest grid whose cells fit into a queue entry. */
        const val MAX_CELLS = (1L shl CELL_BITS) - 1
    }

    /**
     * Looks for the cheapest path from [start] to [goal].
     *
     * @param heading where the robot looks at the start
     */
    fun search(start: Point, goal: Point, space: GridSpace, heading: TiltAngle): PathSearch {
        val startX = start.x.toInt()
        val startY = start.y.toInt()
        val goalX = goal.x.toInt()
        val goalY = goal.y.toInt()
        if (!space.contains(startX, startY) || !space.isFree(goalX, goalY)) {
            return PathSearch(emptyList(), ExploredCells { emptyList() })
        }

        val height = space.height
        require(space.width.toLong() * height <= MAX_CELLS) { "Grid is too large to pack a cell into a queue entry" }
        val cost = IntArray(space.width * height * HEADINGS) { NOT_VISITED }
        // The previous cell follows from the heading, so only the previous heading is stored.
        val parent = ByteArray(cost.size) { NO_PARENT }
        val open = PriorityQueue<Long>()

        fun visit(x: Int, y: Int, direction: Int, newCost: Int, from: Byte) {
            val cell = (x * height + y) * HEADINGS
            // Useless if the robot can be here with another heading and turn for the same cost.
            for (known in 0 until HEADINGS) {
                if (cost[cell + known] + quarterTurns(known, direction) * TURN_COST <= newCost) return
            }
            val state = cell + direction
            cost[state] = newCost
            parent[state] = from
            val left = estimate(goalX - x, goalY - y, direction)
            // Ordered by total estimate, then by the distance left, so that ties go towards the goal.
            open.add(
                ((newCost + left).toLong() shl LEFT_BITS + STATE_BITS) or
                    (minOf(left, MAX_LEFT).toLong() shl STATE_BITS) or
                    state.toLong(),
            )
        }

        fun finish(path: List<Point>) =
            PathSearch(path, ExploredCells { getExplored(cost, open, height, goalX, goalY) })

        for (direction in 0 until HEADINGS) visit(startX, startY, direction, turnCost(heading, direction), NO_PARENT)
        while (open.isNotEmpty()) {
            val entry = open.poll()
            val state = (entry and STATE_MASK).toInt()
            val direction = state % HEADINGS
            val x = state / HEADINGS / height
            val y = state / HEADINGS % height
            if (x == goalX && y == goalY) return finish(buildPath(state, parent, height))

            // A cheaper way to this state was queued later, and this entry is out of date.
            val total = (entry ushr LEFT_BITS + STATE_BITS).toInt()
            if (total > cost[state] + estimate(goalX - x, goalY - y, direction)) continue

            for (next in 0 until HEADINGS) {
                val nextX = x + STEP_X[next]
                val nextY = y + STEP_Y[next]
                if (!space.isFree(nextX, nextY)) continue
                val nextCost = cost[state] + 1 + quarterTurns(direction, next) * TURN_COST
                visit(nextX, nextY, next, nextCost, direction.toByte())
            }
        }
        return finish(emptyList())
    }

    /** The search has looked at every state it has queued, except for those that still wait in [open]. */
    private fun getExplored(cost: IntArray, open: Iterable<Long>, height: Int, goalX: Int, goalY: Int): List<Point> {
        val waiting = BitSet()
        open.forEach { entry ->
            val state = (entry and STATE_MASK).toInt()
            val cell = state / HEADINGS
            val left = estimate(goalX - cell / height, goalY - cell % height, state % HEADINGS)
            // With another total it is out of date: the state has been left through a cheaper entry.
            if ((entry ushr LEFT_BITS + STATE_BITS).toInt() == cost[state] + left) waiting.set(state)
        }
        return (0 until cost.size / HEADINGS)
            .filter { cell ->
                (cell * HEADINGS until (cell + 1) * HEADINGS).any { cost[it] != NOT_VISITED && !waiting[it] }
            }
            .map { Point(it / height, it % height) }
    }

    /** Never more than the real cost, so the first path found is the best one. */
    private fun estimate(dx: Int, dy: Int, direction: Int): Int {
        // The robot has to go in one direction along each axis, and to look there at least once.
        val alongX = if (dx < 0) 1 else 3
        val alongY = if (dy > 0) 0 else 2
        val turns = when {
            dx == 0 && dy == 0 -> 0
            dx == 0 -> quarterTurns(direction, alongY)
            dy == 0 -> quarterTurns(direction, alongX)
            else -> 1 + minOf(quarterTurns(direction, alongX), quarterTurns(direction, alongY))
        }
        return abs(dx) + abs(dy) + turns * TURN_COST
    }

    private fun quarterTurns(from: Int, to: Int): Int {
        val turns = abs(from - to)
        return if (turns == 3) 1 else turns
    }

    private fun turnCost(heading: TiltAngle, direction: Int): Int {
        val degrees = abs(heading.degrees - direction * 90)
        return (minOf(degrees, 360 - degrees) / 90 * TURN_COST).roundToInt()
    }

    private fun buildPath(goalState: Int, parent: ByteArray, height: Int): List<Point> {
        val path = mutableListOf<Point>()
        var x = goalState / HEADINGS / height
        var y = goalState / HEADINGS % height
        var direction = goalState % HEADINGS
        while (true) {
            path.add(Point(x, y))
            val previous = parent[(x * height + y) * HEADINGS + direction]
            if (previous == NO_PARENT) return path.reversed()
            x -= STEP_X[direction]
            y -= STEP_Y[direction]
            direction = previous.toInt()
        }
    }
}
