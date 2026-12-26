package repository

import exception.GoalTooFarException
import factory.PathFactory
import kotlinx.coroutines.runBlocking
import model.Point
import model.Position
import model.Robot
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

internal class PathRepositoryImplTest {
    private val repository = PathRepositoryImpl(PathFactory())

    private suspend fun getPath(start: Point, goal: Point, isReachable: (Point) -> Boolean = { true }) =
        repository.getPath(Position(start, TiltAngle.ofDegrees(0.0)), goal, isReachable)

    @Test
    fun `GIVEN fractional start more than 1 away from the goal THEN the path has a step to make`() = runBlocking {
        // Cutting off the fraction would put this start into the goal cell
        val path = getPath(Point(-4.17, 0.98), Point(-5, 0))

        assertTrue(path.size >= 2)
        assertEquals(Point(-5.0, 0.0), path.last())
    }

    @Test
    fun `GIVEN points far from the origin THEN the path is found around the wall`() = runBlocking {
        repository.addObstacle((-5..5).map { Point(500, it) })

        val path = getPath(Point(490, 0), Point(510, 0))

        // 20 steps across and 6 around each way
        assertEquals(33, path.size)
        assertEquals(Point(510.0, 0.0), path.last())
    }

    @Test
    fun `GIVEN a search far from the origin THEN its cells are in the world, until it is forgotten`() = runBlocking {
        val wall = (-5..5).map { Point(500, it) }
        repository.addObstacle(wall)

        val path = getPath(Point(490, 0), Point(510, 0))

        val centres = repository.getExploredCells().value!!.centres
        assertTrue(centres.containsAll(path))
        assertTrue(centres.none { it in wall })
        repository.forgetSearch()
        assertNull(repository.getExploredCells().value)
        getPath(Point(490, 0), Point(510, 0))
        repository.clearMemorySpace()
        assertNull(repository.getExploredCells().value)
    }

    @Test
    fun `GIVEN goal too far to search THEN it is told`() {
        listOf(
            Point(2_000_000_000, 2_000_000_000),
            Point(Int.MAX_VALUE, 0),
            Point(Int.MIN_VALUE, 0),
            Point(0, Int.MIN_VALUE),
        ).forEach { goal ->
            assertThrows(GoalTooFarException::class.java) { runBlocking { getPath(Point(0, 0), goal) } }
        }
    }

    @Test
    fun `GIVEN coordinate just below a whole number THEN it belongs to the nearest cell`() = runBlocking {
        val path = getPath(Point(-4e-8, 0.0), Point(2, 0))

        assertEquals(Point(0.0, 0.0), path.first())
        assertEquals(3, path.size)
    }

    @Test
    fun `GIVEN unit steps in turned directions THEN the robot is in the cell of the ideal position`() = runBlocking {
        // Halves are the worst case: the smallest error moves them to another cell
        for (startX in listOf(0.0, 0.5, -0.5)) {
            var point = Point(startX, 0.5)
            var heading = TiltAngle.ofDegrees(0.0)
            val ideal = point
            repeat(20) {
                repeat(4) {
                    repeat(7) { point = point.atDistance(1.0, 90 + heading.degrees) }
                    repeat(18) { heading = heading.rotatedBy(5.0) }
                }
                assertEquals(getPath(ideal, ideal).first(), getPath(point, point).first())
            }
        }
    }

    @Test
    fun `GIVEN gap of one cell THEN widened walls do not close it`() = runBlocking {
        repository.addObstacle((-20..20).filter { it != 3 }.map { Point(5, it) })

        val path = getPath(Point(0, 0), Point(10, 0))

        assertTrue(Point(5, 3) in path)
        assertEquals(17, path.size)
    }

    @Test
    fun `GIVEN goal beside a wall but in its cell THEN the path ends at the goal itself`() = runBlocking {
        val wall = (-20..20).map { Point(5.3, it / 4.0) }
        repository.addObstacle(wall)

        val path = getPath(Point(0, 0), Point(4.7, 2.0))

        // The cells of the wall have x = 5
        assertEquals(listOf(Point(4, 2), Point(4.7, 2.0)), path.takeLast(2))
        // The robot would touch the wall there, or stand in it
        assertTrue(getPath(Point(0, 0), Point(4.95, 2.0)).isEmpty())
        assertTrue(getPath(Point(0, 0), Point(5.3, 2.1)).isEmpty())
    }

    @Test
    fun `GIVEN end of a wall between the goal and the middle of its cell THEN the path comes from another cell`() =
        runBlocking {
            repository.addObstacle((0..85).map { Point(-0.03, 0.51 + it / 10.0) })
            val goal = Point(0.48, 0.45)

            assertEquals(listOf(Point(1, 0), goal), getPath(Point(5, 0), goal).takeLast(2))
        }

    @Test
    fun `GIVEN passage of two units THEN it is passable wherever its walls are`() = runBlocking {
        for (left in listOf(0.0, 0.25, 0.5, 0.75)) {
            repository.clearMemorySpace()
            for (x in listOf(left, left + 2)) repository.addObstacle((-20..20).map { Point(x, it / 4.0) })
            // Around the walls it would be longer than the 21 cells between them
            assertEquals(21, getPath(Point(left + 1, -10.0), Point((left + 1).roundToInt(), 10)).size)
        }
    }

    @Test
    fun `GIVEN occupied start cell THEN the path starts at the nearest free cell that is reachable`() = runBlocking {
        repository.addObstacle((-5..5).map { Point(5, it) })
        val start = Point(5.1, 0.2)

        assertEquals(Point(6, 0), getPath(start, Point(0, 0)).first())
        assertEquals(Point(4, 0), getPath(start, Point(10, 0)) { it.x < 5 }.first())
        assertTrue(getPath(start, Point(10, 0)) { false }.isEmpty())
    }

    @Test
    fun `GIVEN clearance of half a cell THEN the robot fits into it`() {
        assertTrue(Robot.RADIUS < 0.5)
    }
}
