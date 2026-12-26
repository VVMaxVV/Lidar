package factory

import model.Area
import model.Cell
import model.TiltAngle

/**
 * Looks for paths to one goal while the robot moves and the map gets new obstacles.
 * It may remember its last search, so only one search at a time can use it.
 */
internal interface PathPlanner {
    /**
     * Looks for the cheapest path from [start] to the goal. The points of the result are in the world.
     *
     * @param heading where the robot looks at the start
     * @param area where to search: it holds the start, the goal and all the obstacles
     * @param appeared cells that were occupied after the last call; in the first one, the whole map
     */
    suspend fun plan(start: Cell, heading: TiltAngle, area: Area, appeared: List<Cell>): PathSearch
}

/** One algorithm that looks for a path. */
internal interface PathPlannerFactory {
    /** The largest area that it can search. */
    val maxCells: Long

    fun create(goal: Cell): PathPlanner
}
