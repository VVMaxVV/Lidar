package repository

import kotlinx.coroutines.flow.StateFlow
import model.ExploredCells
import model.PathAlgorithm
import model.Point
import model.Position

interface PathRepository {
    /** The algorithms that are implemented, only these can be set. */
    fun getAlgorithms(): Set<PathAlgorithm>

    /** What the next [getPath] uses. */
    fun getAlgorithm(): PathAlgorithm
    fun setAlgorithm(algorithm: PathAlgorithm)

    /** Another number after every change of the algorithm, also after a change there and back. */
    fun getAlgorithmRevision(): Int

    /**
     * The fastest path to [goal] over the free cells of the known map, turns included, or an empty list if there is none.
     * A passage narrower than 2 units can have no free cell, although the robot fits there.
     *
     * It starts at [getStartPoint], where the robot has to go first, and ends exactly at the goal.
     *
     * @param isReachable whether the robot can go from [start] straight to the point
     * @throws exception.GoalTooFarException if the area to search is too large
     */
    suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean): List<Point>

    /** What the last [getPath] has looked at, null after [forgetSearch]. */
    fun getExploredCells(): StateFlow<ExploredCells?>
    fun forgetSearch()

    /** The centre of the free cell where a path from [start] begins, or null if none is reachable. */
    fun getStartPoint(start: Point, isReachable: (Point) -> Boolean): Point?

    /** Whether the straight way keeps its distance from everything seen and crosses no occupied cell. */
    fun isWayClear(from: Point, to: Point): Boolean

    /** Distance from the straight way to the nearest detection. Those out of the planning distance do not count. */
    fun getClearance(from: Point, to: Point): Double
    suspend fun addObstacle(list: List<Point>)
    suspend fun clearMemorySpace()
}
