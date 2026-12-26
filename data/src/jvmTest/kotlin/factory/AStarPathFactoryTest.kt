package factory

import model.Cell
import model.GridSpace
import model.Point
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

internal class AStarPathFactoryTest {
    private val grid = Array(10) { BooleanArray(10) { true } }

    private fun search(goal: Point = Point(8.0, 5.0), heading: Double = 0.0) =
        AStarPathFactory().search(Point(1.0, 5.0), goal, GridSpace(grid), TiltAngle.ofDegrees(heading))

    private fun find(goal: Point = Point(8.0, 5.0), heading: Double = 0.0) = search(goal, heading).path

    private fun cheapest(start: Point, goal: Point, heading: Int) =
        cheapest(Cell(start.x.toInt(), start.y.toInt()), Cell(goal.x.toInt(), goal.y.toInt()), heading) { x, y ->
            x in 0..9 && y in 0..9 && grid[x][y]
        }

    private fun assertSteps(path: List<Point>) = path.zipWithNext { a, b ->
        assertEquals(1, abs(a.x.toInt() - b.x.toInt()) + abs(a.y.toInt() - b.y.toInt()))
        assertTrue(grid[b.x.toInt()][b.y.toInt()])
    }

    @Test
    fun `GIVEN open field THEN the path is the shortest one`() {
        val path = find()

        assertEquals(8, path.size)
        assertEquals(Point(8.0, 5.0), path.last())
        assertSteps(path)
    }

    @Test
    fun `GIVEN wall with a gap at the top THEN the path goes around it`() {
        (0..8).forEach { grid[4][it] = false }

        val path = find()

        // 7 steps across and 4 up and back down
        assertEquals(16, path.size)
        assertSteps(path)
    }

    @Test
    fun `GIVEN solid wall THEN there is no path`() {
        (0..9).forEach { grid[4][it] = false }

        assertTrue(find().isEmpty())
    }

    @Test
    fun `GIVEN the goal straight ahead THEN only the cells of the path are explored`() {
        val search = search(heading = 270.0)

        // The cells beside the path are queued, but nobody has looked at them
        assertEquals(search.path.toSet(), search.explored.centres.toSet())
    }

    @Test
    fun `GIVEN solid wall THEN everything in front of it is explored`() {
        (0..9).forEach { grid[4][it] = false }

        val explored = search().explored.centres

        assertEquals((0..3).flatMap { x -> (0..9).map { Point(x, it) } }.toSet(), explored.toSet())
        assertEquals(40, explored.size)
    }

    @Test
    fun `GIVEN goal that is occupied or outside the grid THEN there is no path`() {
        grid[8][5] = false

        assertTrue(find().isEmpty())
        assertTrue(find(Point(20.0, 5.0)).isEmpty())
    }

    @Test
    fun `GIVEN two walls to go around THEN turns count like steps`() {
        // From the issue: walls at x = 4 (y from -6 to 3) and x = 8 (y from 0 to 8), from (0, 0) to (12, 2)
        fun search(topOfSecondWall: Int): List<Point> {
            val space = Array(20) { BooleanArray(topOfSecondWall + 9) { true } }
            (-6..3).forEach { space[4][it + 7] = false }
            (0..topOfSecondWall).forEach { space[8][it + 7] = false }
            return AStarPathFactory().search(Point(0, 7), Point(12, 9), GridSpace(space), TiltAngle.ofDegrees(0.0)).path
        }

        // The 24 steps with only 4 turns, if the second wall is too long to go over it
        val between = search(topOfSecondWall = 30)
        assertEquals(24, between.size - 1)
        assertEquals(4, turns(between))

        // With the wall from the issue 4 more steps save 2 turns
        val over = search(topOfSecondWall = 8)
        assertEquals(28, over.size - 1)
        assertEquals(2, turns(over))
    }

    @Test
    fun `GIVEN heading THEN the path begins with the direction that needs less turning`() {
        assertEquals(Point(1, 6), find(Point(8, 8), heading = 0.0)[1])
        assertEquals(Point(2, 5), find(Point(8, 8), heading = 270.0)[1])
        assertEquals(Point(1, 6), find(Point(8, 8), heading = 320.0)[1])
        assertEquals(Point(2, 5), find(Point(8, 8), heading = 300.0)[1])
    }

    @Test
    fun `GIVEN random obstacles THEN no path is cheaper`() {
        val random = Random(1)
        repeat(200) {
            grid.forEach { column -> column.indices.forEach { column[it] = random.nextDouble() > 0.3 } }
            grid[1][5] = true
            val goal = Point(random.nextInt(10), random.nextInt(10))
            val heading = random.nextInt(4)
            val isGoalFree = grid[goal.x.toInt()][goal.y.toInt()]

            val search = search(goal, heading * 90.0)
            val path = search.path

            val cost = if (path.isEmpty()) null else path.size - 1 + turns(path, heading * 90.0) * TURN_COST
            assertEquals(if (isGoalFree) cheapest(Point(1, 5), goal, heading) else null, cost)
            assertSteps(path)
            val explored = search.explored.centres
            assertTrue(explored.containsAll(path))
            assertTrue(explored.all { grid[it.x.toInt()][it.y.toInt()] })
        }
    }
}
