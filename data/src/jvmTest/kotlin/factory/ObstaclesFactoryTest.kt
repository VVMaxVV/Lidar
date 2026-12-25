package factory

import model.Line
import model.Location
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import repository.LocationRepository
import kotlin.random.Random

internal class ObstaclesFactoryTest {
    private fun location(walls: List<Line>) = Location("test", walls, Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))

    private fun factory(vararg walls: Line) = factory(walls.toList())

    private fun factory(walls: List<Line>) = ObstaclesFactory(
        object : LocationRepository {
            override fun getLocations() = listOf(location(walls))
        },
    )

    /** Whether some part of the wall is inside the area, found by looking at many points of the wall. */
    private fun isInside(wall: Line, left: Double, right: Double, bottom: Double, top: Double) = (0..2000).any {
        val share = it / 2000.0
        val x = wall.startPoint.x + (wall.endPoint.x - wall.startPoint.x) * share
        val y = wall.startPoint.y + (wall.endPoint.y - wall.startPoint.y) * share
        x in left..right && y in bottom..top
    }

    @Test
    fun `GIVEN random walls and areas THEN the chunks miss no wall that a search of all walls finds`() {
        val random = Random(1)

        // Whole numbers: walls often go along chunk borders and through their corners
        fun coordinate() = random.nextInt(-9, 10) * 5.0
        var found = 0
        var skipped = 0
        repeat(100) {
            val walls = List(20) {
                val start = Point(coordinate(), coordinate())
                val end = if (random.nextBoolean()) {
                    Point(coordinate(), coordinate())
                } else {
                    Point(random.nextDouble(-45.0, 45.0), random.nextDouble(-45.0, 45.0))
                }
                Line(start, end)
            }
            val factory = factory(walls)
            repeat(20) {
                val left = random.nextDouble(-50.0, 45.0)
                val bottom = random.nextDouble(-50.0, 45.0)
                val right = left + random.nextDouble(0.1, 30.0)
                val top = bottom + random.nextDouble(0.1, 30.0)

                val result = factory.get(Point(left, top), Point(right, bottom))

                val expected = walls.filter { isInside(it, left, right, bottom, top) }
                assertTrue("$left..$right, $bottom..$top: ${expected - result.toSet()}", result.containsAll(expected))
                assertEquals(result.distinct(), result)
                found += expected.size
                skipped += walls.size - result.size
            }
        }
        // Both happen often, so neither "everything" nor "nothing" passes
        assertTrue("$found found", found > 1000)
        assertTrue("$skipped skipped", skipped > 1000)
    }

    @Test
    fun `GIVEN walls on chunk borders THEN an area that ends on the border finds them`() {
        // The borders are at -15, -5, 5 and 15 on both axes
        for (border in listOf(-15.0, -5.0, 5.0, 15.0)) {
            val vertical = Line(Point(border, -2.0), Point(border, 2.0))
            val horizontal = Line(Point(-2.0, border), Point(2.0, border))
            val factory = factory(vertical, horizontal)

            for (side in listOf(-3.0, 3.0)) {
                assertEquals(listOf(vertical), factory.get(Point(border + side, 1.0), Point(border, -1.0)))
                assertEquals(listOf(horizontal), factory.get(Point(-1.0, border + side), Point(1.0, border)))
            }
        }
    }

    @Test
    fun `GIVEN wall with negative coordinates THEN it is found along its whole length and only there`() {
        val wall = Line(Point(-42, -27), Point(-8, -13))
        val factory = factory(wall)

        for (share in 0..10) {
            val point = Point(-42 + 3.4 * share, -27 + 1.4 * share)
            val area = factory.get(point.movedBy(-0.1, 0.1), point.movedBy(0.1, -0.1))
            assertEquals("$point", listOf(wall), area)
        }
        // The same area mirrored to positive coordinates
        assertTrue(factory.get(Point(8, 27), Point(42, 13)).isEmpty())
    }

    @Test
    fun `GIVEN corners of the area in any order THEN the walls are the same`() {
        val wall = Line(Point(-20, 0), Point(20, 0))
        val factory = factory(wall)
        val corners = listOf(Point(-12, 12), Point(12, -12), Point(-12, -12), Point(12, 12))

        corners.forEach { first ->
            val opposite = Point(-first.x, -first.y)
            assertEquals(listOf(wall), factory.get(first, opposite))
        }
    }

    @Test
    fun `GIVEN changed location THEN only its walls are found`() {
        val old = Line(Point(0, 0), Point(1, 0))
        val new = Line(Point(0, 1), Point(1, 1))
        val factory = factory(old)

        factory.changeLocation(location(listOf(new)))

        assertEquals(listOf(new), factory.get(Point(-4, 4), Point(4, -4)))
    }
}
