package useCase.impl

import kotlinx.coroutines.test.runTest
import model.Line
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import repository.PathRepository
import service.CollisionDetector
import kotlin.math.roundToInt

internal class GetPathUseCaseTest {
    private val start = Position(Point(0, 0), TiltAngle.ofDegrees(0.0))
    private val stairs = listOf(Point(0, 0), Point(0, 1), Point(1, 1), Point(1, 2), Point(2, 2), Point(2, 3))

    private fun useCase(isClear: (Point, Point) -> Boolean) = GetPathUseCaseImpl(
        object : PathRepository by EmptyMap() {
            override suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean) = stairs
            override fun isWayClear(from: Point, to: Point) = isClear(from, to)
        },
        CollisionDetector(FakeWalls()),
    )

    /** The robot beside the wall at x = 0.45 finds no path from where it stands. */
    private fun escapingUseCase(searches: MutableList<Point>, isFound: (Point) -> Boolean) = GetPathUseCaseImpl(
        object : PathRepository by EmptyMap() {
            override fun getStartPoint(start: Point, isReachable: (Point) -> Boolean) =
                Point(start.x.roundToInt(), start.y.roundToInt())

            override suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean): List<Point> {
                searches.add(start.currentCoordinates)
                return if (isFound(start.currentCoordinates)) listOf(goal) else emptyList()
            }
        },
        CollisionDetector(FakeWalls(listOf(Line(Point(0.45, -5.0), Point(0.45, 5.0))))),
    )

    @Test
    fun `GIVEN no path from the start THEN the robot first makes room for itself away from the wall`() = runTest {
        val goal = Point(-9, 0)

        val path = escapingUseCase(mutableListOf()) { it.x < -0.5 }.execute(start, goal)

        assertEquals(2, path.size)
        assertEquals(goal, path.last())
        // The shortest escapes stay in the cell of the start, the next ones reach another cell
        assertEquals(0.6, start.currentCoordinates.getDistance(path.first()), 1e-9)
        assertTrue("$path", path.first().x < 0)
    }

    @Test
    fun `GIVEN goal that cannot be reached THEN every start cell is searched once`() = runTest {
        val searches = mutableListOf<Point>()

        assertTrue(escapingUseCase(searches) { false }.execute(start, Point(-9, 0)).isEmpty())

        // The cell of the start and those to the left, above and below
        assertEquals("$searches", 4, searches.size)
    }

    @Test
    fun `GIVEN clear map THEN the path goes straight to the goal`() = runTest {
        assertEquals(listOf(Point(2, 3)), useCase { _, _ -> true }.execute(start, Point(2, 3)))
    }

    @Test
    fun `GIVEN obstacle beside the path THEN only the points that are needed stay`() = runTest {
        // Nothing past the corner can be reached directly
        val corner = Point(1, 2)
        val useCase = useCase { from, to -> from == corner || to.y <= corner.y && to.x <= corner.x }

        assertEquals(listOf(corner, Point(2, 3)), useCase.execute(start, Point(2, 3)))
    }

    @Test
    fun `GIVEN no clear short cut THEN every point stays`() = runTest {
        assertEquals(stairs, useCase { _, _ -> false }.execute(start, Point(2, 3)))
    }
}
