package factory

import model.ExploredCells
import model.Point

/**
 * What a search has come to.
 *
 * @property path points from the start to the goal inclusive, or an empty list if the goal cannot be reached
 */
internal class PathSearch(val path: List<Point>, val explored: ExploredCells)
