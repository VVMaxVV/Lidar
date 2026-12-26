package factory

import model.Area
import model.Cell
import model.ExploredCells
import model.GridSpace
import model.Point
import model.TiltAngle

/** Remembers only the obstacles, and searches from the beginning every time. */
internal class FullSearchPlanner(private val goal: Cell, private val pathFactory: PathFactory) : PathPlanner {
    private val obstacles = mutableListOf<Cell>()

    override suspend fun plan(start: Cell, heading: TiltAngle, area: Area, appeared: List<Cell>): PathSearch {
        obstacles += appeared
        val grid = Array(area.width) { BooleanArray(area.height) { true } }
        obstacles.forEach { grid[it.x - area.minX][it.y - area.minY] = false }

        fun toGrid(cell: Cell) = Point(cell.x - area.minX, cell.y - area.minY)

        fun toWorld(points: List<Point>) = points.map { it.movedBy(area.minX.toDouble(), area.minY.toDouble()) }

        val search = pathFactory.search(toGrid(start), toGrid(goal), GridSpace(grid), heading)
        return PathSearch(toWorld(search.path), ExploredCells { toWorld(search.explored.centres) })
    }
}

internal class FullSearchPlannerFactory(private val pathFactory: PathFactory) : PathPlannerFactory {
    override val maxCells = pathFactory.maxCells

    override fun create(goal: Cell) = FullSearchPlanner(goal, pathFactory)
}
