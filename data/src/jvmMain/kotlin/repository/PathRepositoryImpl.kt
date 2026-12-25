package repository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.StateFlow

import factory.PathFactory
import kotlin.math.roundToInt
import model.GridSpace
import model.Point

private const val ARRAY_SIZE = 100

internal class PathRepositoryImpl(
    private val pathFactory: PathFactory
) : PathRepository, GoalPointRepository {
    private var patencyArray = Array(ARRAY_SIZE) { BooleanArray(ARRAY_SIZE) { true } }

    private val goalPoint = MutableStateFlow<Point?>(null)

    override suspend fun getPath(start: Point, goal: Point): List<Point> {
        // The search works on a copy, because new obstacles can arrive while it runs.
        val space = GridSpace(Array(ARRAY_SIZE) { patencyArray[it].copyOf() })
        return withContext(Dispatchers.Default) {
            pathFactory.get(
                start = toCell(start),
                goal = toCell(goal),
                space = space
            ).map {
                Point(it.x.toDouble() - ARRAY_SIZE / 2 + 1, it.y.toDouble() - ARRAY_SIZE / 2 + 1)
            }
        }
    }

    /** The nearest grid cell. Obstacles and the search must round the same way. */
    private fun toCell(point: Point) = Point(
        point.x.toFloat().roundToInt() + ARRAY_SIZE / 2 - 1,
        point.y.toFloat().roundToInt() + ARRAY_SIZE / 2 - 1
    )

    override suspend fun addObstacle(list: List<Point>) {
        val tempList = list.toList()
        tempList.forEach {
            val cell = toCell(it)
            val x = cell.x.toInt()
            val y = cell.y.toInt()
            if (x in 0 until ARRAY_SIZE && y in 0 until ARRAY_SIZE) patencyArray[x][y] = false
        }
    }

    override suspend fun clearMemorySpace() {
        patencyArray = Array(ARRAY_SIZE) { BooleanArray(ARRAY_SIZE) { true } }
    }

    override fun setGoalPoint(goal: Point) {
        goalPoint.value = goal
    }

    override fun getGoalPoint(): StateFlow<Point?> = goalPoint
}
