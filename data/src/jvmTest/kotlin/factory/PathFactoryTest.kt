package factory

import model.GridSpace
import model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

internal class PathFactoryTest {
    private val grid = Array(10) { BooleanArray(10) { true } }

    private fun find(goal: Point = Point(8.0, 5.0)) = PathFactory().get(Point(1.0, 5.0), goal, GridSpace(grid))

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
    fun `GIVEN goal that is occupied or outside the grid THEN there is no path`() {
        grid[8][5] = false

        assertTrue(find().isEmpty())
        assertTrue(find(Point(20.0, 5.0)).isEmpty())
    }
}
