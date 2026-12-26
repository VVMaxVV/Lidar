package factory

import model.ExploredCells
import model.GridSpace
import model.Point
import model.TiltAngle

/** Finds the paths of A*, and tells that it has looked only at their ends. */
internal class FakePathFactory(private val onSearch: () -> Unit = {}) : PathFactory {
    private val aStar = AStarPathFactory()
    override val maxCells = aStar.maxCells
    var searches = 0
        private set

    override fun search(start: Point, goal: Point, space: GridSpace, heading: TiltAngle): PathSearch {
        searches++
        onSearch()
        return PathSearch(aStar.search(start, goal, space, heading).path, ExploredCells { listOf(start, goal) })
    }
}
