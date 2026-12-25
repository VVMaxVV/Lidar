package factory

import model.GridSpace
import model.Point
import java.util.PriorityQueue
import kotlin.math.abs

private const val NOT_VISITED = Int.MAX_VALUE
private const val NO_PARENT = -1
private const val FIELD_BITS = 20
private const val FIELD_MASK = (1L shl FIELD_BITS) - 1

/** A* over a grid with four-way movement. Cells are addressed as x * height + y. */
internal class PathFactory {
    companion object {
        /** The largest grid whose cells fit into a queue entry. */
        const val MAX_CELLS = FIELD_MASK
    }

    /** Points from [start] to [goal] inclusive, or an empty list if the goal cannot be reached. */
    fun get(start: Point, goal: Point, space: GridSpace): List<Point> {
        val startX = start.x.toInt()
        val startY = start.y.toInt()
        val goalX = goal.x.toInt()
        val goalY = goal.y.toInt()
        if (!space.contains(startX, startY) || !space.isFree(goalX, goalY)) return emptyList()

        val height = space.height
        require(space.width.toLong() * height <= MAX_CELLS) { "Grid is too large to pack a cell into a queue entry" }
        val startCell = startX * height + startY
        val goalCell = goalX * height + goalY
        val cost = IntArray(space.width * height) { NOT_VISITED }
        val parent = IntArray(space.width * height) { NO_PARENT }
        val open = PriorityQueue<Long>()

        // Manhattan distance never overestimates a four-way path, so the first path found is the shortest.
        fun estimate(x: Int, y: Int) = abs(x - goalX) + abs(y - goalY)

        // Ordered by total estimate, then by the distance left, so that ties go towards the goal.
        fun push(cell: Int, total: Int, left: Int) =
            open.add((total.toLong() shl 2 * FIELD_BITS) or (left.toLong() shl FIELD_BITS) or cell.toLong())

        cost[startCell] = 0
        push(startCell, estimate(startX, startY), estimate(startX, startY))
        while (open.isNotEmpty()) {
            val entry = open.poll()
            val cell = (entry and FIELD_MASK).toInt()
            if (cell == goalCell) return buildPath(start, cell, parent, height)

            val x = cell / height
            val y = cell % height
            // A cheaper way to this cell was queued later, and this entry is out of date.
            if ((entry ushr 2 * FIELD_BITS).toInt() > cost[cell] + estimate(x, y)) continue

            fun visit(nextX: Int, nextY: Int) {
                if (!space.isFree(nextX, nextY)) return
                val next = nextX * height + nextY
                if (cost[cell] + 1 >= cost[next]) return
                cost[next] = cost[cell] + 1
                parent[next] = cell
                val left = estimate(nextX, nextY)
                push(next, cost[next] + left, left)
            }
            visit(x, y - 1)
            visit(x, y + 1)
            visit(x - 1, y)
            visit(x + 1, y)
        }
        return emptyList()
    }

    private fun buildPath(start: Point, goalCell: Int, parent: IntArray, height: Int): List<Point> {
        val path = mutableListOf<Point>()
        var cell = goalCell
        while (parent[cell] != NO_PARENT) {
            path.add(Point((cell / height).toDouble(), (cell % height).toDouble()))
            cell = parent[cell]
        }
        path.add(Point(start.x.toDouble(), start.y.toDouble()))
        return path.reversed()
    }
}
