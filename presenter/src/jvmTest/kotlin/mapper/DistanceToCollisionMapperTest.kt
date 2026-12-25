package mapper

import model.LidarConfiguration
import model.Line
import model.Point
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
}
