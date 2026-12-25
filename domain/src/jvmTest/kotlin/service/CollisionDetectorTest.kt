package service

import model.Line
import model.Point
import model.Robot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import useCase.impl.FakeWalls

internal class CollisionDetectorTest {
    // The robot is on the right of it, at y = 0 unless said otherwise
    private val wall = Line(Point(0, -5), Point(0, 5))

    private fun isWayFree(start: Point, end: Point, vararg walls: Line = arrayOf(wall)) =
        CollisionDetector(FakeWalls(walls.toList())).isWayFree(start, end)

    private fun follow(start: Point, end: Point) = CollisionDetector(FakeWalls(listOf(wall))).follow(start, end)

    @Test
    fun `GIVEN free way THEN the robot gets to its end`() {
        assertEquals(Stop(Point(1, 3), contact = null), follow(Point(2, 0), Point(1, 3)))
    }

    @Test
    fun `GIVEN way into a wall THEN the robot stops near it and the touched point is known`() {
        val stop = follow(Point(1, 1), Point(-1, 1))

        assertEquals(Robot.RADIUS, stop.point.x, 0.002)
        assertTrue(stop.point.x >= Robot.RADIUS)
        assertEquals(Point(0, 1), stop.contact)
        // The next step into the wall changes nothing, along the wall it is free
        assertEquals(stop.point.x, follow(stop.point, Point(-1, 1)).point.x, 0.002)
        assertNull(follow(stop.point, stop.point.movedBy(0.0, 1.0)).contact)
        assertNull(follow(stop.point, stop.point.movedBy(1.0, 0.0)).contact)
    }

    @Test
    fun `GIVEN end of a wall beside the way THEN the end is the touched point`() {
        assertEquals(Point(0, 5), follow(Point(2.0, 5.3), Point(-2.0, 5.3)).contact)
    }

    @Test
    fun `GIVEN way towards a wall THEN it ends where the robot touches the wall`() {
        assertTrue(isWayFree(Point(2, 0), Point(Robot.RADIUS, 0.0)))
        assertFalse(isWayFree(Point(2, 0), Point(Robot.RADIUS - 0.01, 0.0)))
    }

    @Test
    fun `GIVEN way that passes the end of a wall THEN the distance in the middle of the way counts`() {
        assertTrue(isWayFree(Point(-3.0, 5.41), Point(3.0, 5.41)))
        assertFalse(isWayFree(Point(-3.0, 5.39), Point(3.0, 5.39)))
    }

    @Test
    fun `GIVEN robot touching a wall THEN it can drive along it`() {
        assertTrue(isWayFree(Point(Robot.RADIUS, -20.0), Point(Robot.RADIUS, 20.0)))
    }

    @Test
    fun `GIVEN robot too close to a wall THEN it can only move away`() {
        for (x in listOf(0.3, 0.01, 1e-6)) {
            val start = Point(x, 0.0)

            assertTrue(isWayFree(start, Point(1, 0)))
            assertTrue(isWayFree(start, Point(x + 0.001, 1.0)))
            assertFalse(isWayFree(start, Point(-1, 0)))
            assertFalse(isWayFree(start, Point(x / 2, 1.0)))
            // Far away in the end, but through the wall
            assertFalse(isWayFree(start, Point(-20, 3)))
        }
        assertTrue(isWayFree(Point(0.3, 0.0), Point(0.3, 1.0)))
    }

    @Test
    fun `GIVEN robot on a wall THEN it can leave to both sides and not drive inside`() {
        assertTrue(isWayFree(Point(0, 0), Point(1, 0)))
        assertTrue(isWayFree(Point(0, 0), Point(-1, 0)))
        assertFalse(isWayFree(Point(0, 0), Point(0, 1)))
    }

    @Test
    fun `GIVEN robot on a wall WHEN it does not go anywhere THEN the wall does not stop it`() {
        assertEquals(Stop(Point(0, 0), contact = null), follow(Point(0, 0), Point(0, 0)))
    }

    @Test
    fun `GIVEN steps of any size towards a wall THEN the robot stops at its radius`() {
        for (step in listOf(0.001, 0.03, 0.7)) {
            var point = Point(3, 0)
            repeat((4 / step).toInt()) {
                val next = point.movedBy(-step, step / 10)
                if (isWayFree(point, next)) point = next
            }
            assertTrue(point.x >= Robot.RADIUS - 1e-6)
            assertEquals(Robot.RADIUS, point.x, step + 1e-6)
        }
    }

    @Test
    fun `GIVEN two walls THEN the robot leaves their corner between them`() {
        val walls = arrayOf(wall, Line(Point(0, -5), Point(5, -5)))
        val corner = Point(0.2, -4.8)

        assertTrue(isWayFree(corner, Point(1, -4), *walls))
        assertFalse(isWayFree(corner, Point(1.0, -4.9), *walls))
        assertFalse(isWayFree(corner, Point(0.1, -4.0), *walls))
    }
}
