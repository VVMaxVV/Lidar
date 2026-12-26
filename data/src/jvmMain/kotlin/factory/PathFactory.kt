package factory

import model.GridSpace
import model.Point
import model.TiltAngle

/** An algorithm that looks for a path on a map that does not change. */
internal interface PathFactory {
    /** The largest grid that it can search. */
    val maxCells: Long

    /**
     * Looks for the cheapest path from [start] to [goal].
     *
     * @param heading where the robot looks at the start
     */
    fun search(start: Point, goal: Point, space: GridSpace, heading: TiltAngle): PathSearch
}
