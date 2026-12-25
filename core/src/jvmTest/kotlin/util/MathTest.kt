package util

import model.Line
import model.Point
import model.Ray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sqrt

private const val ACCURACY = 0.001

internal class MathTest {
    @Test
    fun `GIVEN angle in degree WHEN the toRadians method is called THEN expected angle in radians`() {
        assertEquals(0.0, 0.0.toRadians(), ACCURACY)
        assertEquals(PI / 4, 45.0.toRadians(), ACCURACY)
        assertEquals(PI / 2, 90.0.toRadians(), ACCURACY)
        assertEquals(PI, 180.0.toRadians(), ACCURACY)
        assertEquals(1.5 * PI, 270.0.toRadians(), ACCURACY)
        assertEquals(2 * PI, 360.0.toRadians(), ACCURACY)
        assertEquals(3 * PI, 540.0.toRadians(), ACCURACY)
        assertEquals(4 * PI, 720.0.toRadians(), ACCURACY)
    }

    @Test
    fun `GIVEN distance, angle, current position WHEN the getX method is called THEN expected x coordinate satisfying the conditions of the arguments`() {
        // GIVEN
        val distance = sqrt(2.0)
        val angle = 45.0
        val currentPositionX = 1.0
        val expectedX = 2.0

        // WHEN
        val actualX = getX(distance, angle, currentPositionX)

        // THEN
        assertEquals(expectedX, actualX, ACCURACY)
    }

    @Test
    fun `GIVEN distance, angle and currentPositionX are zero WHEN the getX method called THEN expected x coordinate satisfying the conditions of the arguments`() {
        val distance = 0.0
        val angle = 0.0
        val currentPositionX = 0.0
        val expectedX = 0.0

        val actualX = getX(distance, angle, currentPositionX)

        assertEquals(expectedX, actualX, ACCURACY)
    }

    @Test
    fun `GIVEN distance and angle are zero WHEN the getX method called THEN expected x coordinate satisfying the conditions of the arguments`() {
        val distance = 0.0
        val angle = 0.0
        val currentPositionX = 1.0
        val expectedX = 1.0

        val actualX = getX(distance, angle, currentPositionX)

        assertEquals(expectedX, actualX, ACCURACY)
    }

    @Test
    fun `GIVEN currentPositionX is zero WHEN the getX method called THEN expected x coordinate satisfying the conditions of the arguments`() {
        val distance = sqrt(2.0)
        val angle = 45.0
        val currentPositionX = 0.0
        val expectedX = 1.0

        val actualX = getX(distance, angle, currentPositionX)

        assertEquals(expectedX, actualX, ACCURACY)
    }

    @Test
    fun `GIVEN currentPositionX is not zero WHEN the getX method called THEN expected x coordinate satisfying the conditions of the arguments`() {
        val distance = sqrt(2.0)
        val angle = 45.0
        val currentPositionX = 1.0
        val expectedX = 2.0

        val actualX = getX(distance, angle, currentPositionX)

        assertEquals(expectedX, actualX, ACCURACY)
    }

    @Test
    fun `GIVEN distance, angle, current position WHEN the getY method is called THEN expected y coordinate satisfying the conditions of the arguments`() {
        // GIVEN
        val distance = sqrt(2.0)
        val angle = 45.0
        val currentPositionY = 1.0
        val expectedY = 2.0

        // WHEN
        val actualY = getY(distance, angle, currentPositionY)

        // THEN
        assertEquals(expectedY, actualY, ACCURACY)
    }

    @Test
    fun `GIVEN distance, angle and currentPositionY are zero WHEN the getY method called THEN expected y coordinate satisfying the conditions of the arguments`() {
        val distance = 0.0
        val angle = 0.0
        val currentPositionY = 0.0
        val expectedY = 0.0

        val actualY = getY(distance, angle, currentPositionY)

        assertEquals(expectedY, actualY, ACCURACY)
    }

    @Test
    fun `GIVEN distance and angle are zero WHEN the getY method called THEN expected y coordinate satisfying the conditions of the arguments`() {
        val distance = 0.0
        val angle = 0.0
        val currentPositionY = 1.0
        val expectedY = 1.0

        val actualY = getY(distance, angle, currentPositionY)

        assertEquals(expectedY, actualY, ACCURACY)
    }

    @Test
    fun `GIVEN currentPositionY is zero WHEN the getY method called THEN expected y coordinate satisfying the conditions of the arguments`() {
        val distance = sqrt(2.0)
        val angle = 45.0
        val currentPositionY = 0.0
        val expectedY = 1.0

        val actualY = getY(distance, angle, currentPositionY)

        assertEquals(expectedY, actualY, ACCURACY)
    }

    @Test
    fun `GIVEN currentPositionY is not zero WHEN the getY method called THEN expected y coordinate satisfying the conditions of the arguments`() {
        val distance = sqrt(2.0)
        val angle = 45.0
        val currentPositionY = 1.0
        val expectedY = 2.0

        val actualY = getY(distance, angle, currentPositionY)

        assertEquals(expectedY, actualY, ACCURACY)
    }

    @Test
    fun `GIVEN two parallel rays WHEN the getPointIntersectionOfLines is called THEN expected null`() {
        // GIVEN
        val ray = Ray(Point(0.0, 0.0), Point(0.0, 1.0))
        val wall = Line(Point(1.0, 0.0), Point(1.0, 1.0))

        // WHEN
        val result = getPointIntersectionOfLines(ray, wall)

        // THEN
        assertNull(result)
    }

    @Test
    fun `GIVEN two intersection rays WHEN the getPointIntersectionOfLines is called THEN expected intersection point`() {
        // GIVEN
        val ray = Ray(Point(0.0, 0.0), Point(0.0, 10.0))
        val wall = Line(Point(-1.0, 5.0), Point(1.0, 5.0))
        val expected = Point(0.0, 5.0)

        // WHEN
        val result = getPointIntersectionOfLines(ray, wall)

        // THEN
        assertEquals(expected, result)
    }

    @Test
    fun `GIVEN two non-intersecting rays && first above second WHEN the getPointIntersectionOfLines is called THEN expected null`() {
        // GIVEN
        val ray = Ray(Point(0.0, 0.0), Point(1.0, 1.0))
        val wall = Line(Point(0.0, 1.0), Point(1.0, 2.0))

        // WHEN
        val result = getPointIntersectionOfLines(ray, wall)

        // THEN
        assertNull(result)
    }

    @Test
    fun `GIVEN two non-intersecting rays && first below second WHEN the getPointIntersectionOfLines is called THEN expected null`() {
        // GIVEN
        val ray = Ray(Point(0.0, 0.0), Point(1.0, 1.0))
        val wall = Line(Point(1.0, 0.0), Point(2.0, 1.0))

        // WHEN
        val result = getPointIntersectionOfLines(ray, wall)

        // THEN
        assertNull(result)
    }

    @Test
    fun `GIVEN two non-intersecting rays && first left of second WHEN the getPointIntersectionOfLines is called THEN expected null`() {
        // GIVEN
        val ray = Ray(Point(0.0, 0.0), Point(1.0, 1.0))
        val wall = Line(Point(1.0, 0.0), Point(2.0, 1.0))

        // WHEN
        val result = getPointIntersectionOfLines(ray, wall)

        // THEN
        assertNull(result)
    }

    @Test
    fun `GIVEN two non-intersecting rays && first right of second WHEN the getPointIntersectionOfLines is called THEN expected null`() {
        // GIVEN
        val ray = Ray(Point(1.0, 0.0), Point(2.0, 1.0))
        val wall = Line(Point(0.0, 0.0), Point(1.0, 1.0))

        // WHEN
        val result = getPointIntersectionOfLines(ray, wall)

        // THEN
        assertNull(result)
    }

    @Test
    fun `GIVEN two non-intersecting rays && test intersection before start first ray WHEN the getPointIntersectionOfLines is called THEN expected null`() {
        // GIVEN
        val ray = Ray(Point(0.0, 0.0), Point(1.0, 1.0))
        val wall = Line(Point(2.0, 0.0), Point(2.0, 2.0))

        // WHEN
        val result = getPointIntersectionOfLines(ray, wall)

        // THEN
        assertNull(result)
    }

    @Test
    fun `GIVEN two non-intersecting rays && test intersection after end first ray WHEN the getPointIntersectionOfLines is called THEN expected null`() {
        // GIVEN
        val ray = Ray(Point(0.0, 0.0), Point(1.0, 1.0))
        val wall = Line(Point(-1.0, 1.0), Point(-0.5, 1.5))

        // WHEN
        val result = getPointIntersectionOfLines(ray, wall)

        // THEN
        assertNull(result)
    }

    @Test
    fun `GIVEN two non-intersecting rays && test intersection before start second ray WHEN the getPointIntersectionOfLines is called THEN expected null`() {
        // GIVEN
        val ray = Ray(Point(0.0, 0.0), Point(1.0, 1.0))
        val wall = Line(Point(1.0, 2.0), Point(2.0, 2.0))

        // WHEN
        val result = getPointIntersectionOfLines(ray, wall)

        // THEN
        assertNull(result)
    }

    @Test
    fun `GIVEN two non-intersecting rays && test intersection after end second ray WHEN the getPointIntersectionOfLines is called THEN expected null`() {
        // GIVEN
        val ray = Ray(Point(0.0, 0.0), Point(1.0, 1.0))
        val wall = Line(Point(2.0, 2.0), Point(3.0, 3.0))

        // WHEN
        val result = getPointIntersectionOfLines(ray, wall)

        // THEN
        assertNull(result)
    }

    @Test
    fun `GIVEN step that ends just before a wall because of rounding THEN it touches the wall`() {
        val wall = Line(Point(10, -10), Point(10, 10))

        assertNotNull(getPointIntersectionOfLines(Line(Point(9, 0), Point(9.999999999999998, 0.0)), wall))
        assertNull(getPointIntersectionOfLines(Line(Point(9, 0), Point(9.99, 0.0)), wall))
    }

    @Test
    fun `GIVEN position just before a wall WHEN stepping away THEN nothing is crossed`() {
        val wall = Line(Point(10, -10), Point(10, 10))

        assertNull(getPointIntersectionOfLines(Line(Point(9.999999999999998, 0.0), Point(9, 0)), wall))
    }

    @Test
    fun `GIVEN ray into a corner of two walls THEN it does not slip between them`() {
        val corner = Point(0.1 + 0.2, 0.7)
        val ray = Ray(Point(0, 0), Point(corner.x * 3, corner.y * 3))

        listOf(Line(Point(-5.0, 0.7), corner), Line(corner, Point(5.0, 0.7))).forEach {
            assertNotNull(getPointIntersectionOfLines(ray, it))
        }
    }
}
