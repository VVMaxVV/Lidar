package model

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.sqrt

internal class PointTest {
    @Test
    fun `GIVEN whole coordinates THEN the point equals the one with fractional type`() {
        assertEquals(Point(1.0, 1.0), Point(1, 1))
        assertEquals(Point(1.0, 1.0).hashCode(), Point(1, 1).hashCode())
    }

    @Test
    fun `GIVEN coordinate that does not fit in Float THEN it is kept exactly`() {
        assertEquals(16_777_217.5, Point(16_777_216.5, 0.0).movedBy(1.0, 0.0).x, 0.0)
    }

    @Test
    fun `GIVEN point WHEN moved THEN a new point is returned and the old one stays`() {
        val point = Point(3, 4)

        assertEquals(Point(5.5, 3.0), point.movedBy(2.5, -1.0))
        assertEquals(Point(3, 4), point)
    }

    @Test
    fun `GIVEN direction and distance THEN the point lies there`() {
        val point = Point(1, 1).atDistance(sqrt(2.0), 45.0)

        assertEquals(2.0, point.x, 1e-9)
        assertEquals(2.0, point.y, 1e-9)
    }

    @Test
    fun `GIVEN two points THEN the distance between them is found`() {
        assertEquals(2 * sqrt(2.0), Point(0, 0).getDistance(Point(2, 2)), 1e-9)
    }

    @Test
    fun `GIVEN coordinate just below a chunk border THEN it belongs to the same chunk as the border`() {
        assertEquals(Chunk(1, -1), Point(5, -5).getChunk())
        assertEquals(Chunk(1, -1), Point(4.999999999999999, -4.999999999999999).getChunk())
        assertEquals(Chunk(0, 0), Point(4.9, -4.9).getChunk())
    }
}
