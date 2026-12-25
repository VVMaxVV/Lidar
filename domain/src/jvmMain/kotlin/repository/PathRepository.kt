package repository

import model.Point
import model.Position

interface PathRepository {
    /**
     * The fastest path to [goal] over the free cells of the known map, turns included, or an empty list if there is none.
     *
     * It starts at the centre of a free cell next to [start], where the robot has to go first, and ends exactly at the goal.
     *
     * @param isReachable whether the robot can go from [start] straight to the point
     * @throws exception.GoalTooFarException if the area to search is too large
     */
    suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean): List<Point>

    /** Whether the straight way keeps its distance from everything seen and crosses no occupied cell. */
    fun isWayClear(from: Point, to: Point): Boolean

    /** Distance from the straight way to the nearest detection. Those out of the planning distance do not count. */
    fun getClearance(from: Point, to: Point): Double
    suspend fun addObstacle(list: List<Point>)
    suspend fun clearMemorySpace()
}
