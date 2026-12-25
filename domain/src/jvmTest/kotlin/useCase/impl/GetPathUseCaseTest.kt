package useCase.impl

import kotlinx.coroutines.test.runTest
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Test
import repository.PathRepository
import service.CollisionDetector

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
