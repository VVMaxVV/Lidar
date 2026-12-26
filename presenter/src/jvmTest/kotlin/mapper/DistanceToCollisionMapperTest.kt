package mapper

import model.LidarConfiguration
import model.Line
import model.Measurement
import model.Point
import model.Ray
import model.sealedClass.DistanceToCollision
import model.sealedClass.DistanceToCollision.OutOfBound
import model.sealedClass.DistanceToCollision.WithinMeasurement
import org.junit.Assert.assertEquals
import org.junit.Test

internal class DistanceToCollisionMapperTest {
    private fun map(view: LidarConfiguration, vararg distances: DistanceToCollision) =
        DistanceToCollisionMapper().toLinesOnView(distances.toList(), view)

    private fun assertLine(start: Point, end: Point, line: Line) {
        assertEquals(0.0, line.startPoint.getDistance(start), 1e-9)
        assertEquals(0.0, line.endPoint.getDistance(end), 1e-9)
    }

    @Test
    fun `GIVEN two sectors THEN every segment is across its own one, the first on the right`() {
        // 90 degrees around the Y axis: borders at 45, 90 and 135
        val lines = map(LidarConfiguration(2, 90.0, 50.0), WithinMeasurement(10.0), WithinMeasurement(20.0))

        val up = Point(0, 0)
        assertEquals(2, lines.size)
        assertLine(up.atDistance(10.0, 90.0), up.atDistance(10.0, 45.0), lines[0])
        assertLine(up.atDistance(20.0, 135.0), up.atDistance(20.0, 90.0), lines[1])
    }

    @Test
    fun `GIVEN sector without a visible obstacle THEN it has no segment and the others keep their place`() {
        val lines = map(
            LidarConfiguration(4, 180.0, 30.0),
            OutOfBound,
            // As far as the view reaches, and further
            WithinMeasurement(30.0),
            WithinMeasurement(31.0),
            WithinMeasurement(29.0),
        )

        // The last sector: from 135 to 180 degrees
        assertLine(Point(0, 0).atDistance(29.0, 180.0), Point(0, 0).atDistance(29.0, 135.0), lines.single())
    }

    @Test
    fun `GIVEN a wall and a free way THEN the seen area ends at the wall and at the visible range`() {
        val view = LidarConfiguration(2, 90.0, 30.0)
        val robot = Point(7, 7)
        val hit = Measurement(Ray(robot, Point(7, 57)), Point(7, 17), WithinMeasurement(10.0))
        val miss = Measurement(Ray(robot, Point(7, 57)), null, OutOfBound)
        val mapper = DistanceToCollisionMapper()

        val area = mapper.toSeenArea(listOf(hit, miss), view)

        val sensor = Point(0, 0)
        val expected = listOf(10.0 to 45.0, 10.0 to 90.0, 30.0 to 90.0, 30.0 to 135.0)
        assertEquals(4, area.size)
        expected.zip(area).forEach { (place, point) ->
            assertEquals(0.0, sensor.atDistance(place.first, place.second).getDistance(point), 1e-9)
        }

        // The middle border goes as far as its free sector
        val borders = listOf(45.0, 90.0, 135.0).map { Ray(sensor, sensor.atDistance(30.0, it)) }
        assertEquals(listOf(area[0], area[2], area[3]), mapper.cutAtSeenArea(borders, area).map { it.end })
        assertEquals(borders, mapper.cutAtSeenArea(borders, emptyList()))
    }
}
