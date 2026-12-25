package repository

import model.Point

interface PathRepository {
    /**
     * A path over the known map, or an empty list if there is none.
     *
     * It starts at the centre of a free cell next to [start], where the robot has to go first.
     *
     * @param isReachable whether the robot can go from [start] straight to the point
     */
    suspend fun getPath(start: Point, goal: Point, isReachable: (Point) -> Boolean): List<Point>
    suspend fun addObstacle(list: List<Point>)
    suspend fun clearMemorySpace()
}
