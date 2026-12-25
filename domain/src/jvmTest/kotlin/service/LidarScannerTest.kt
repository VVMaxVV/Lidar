package service

import factory.RaysFactory
import model.AABBBox
import model.LidarConfiguration
import model.Line
import model.Point
import model.Position
import model.TiltAngle
import model.sealedClass.DistanceToCollision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.atan2

internal class LidarScannerTest {
    // A wall ahead that only the rays with a negative x can reach
    private val wall = Line(Point(-30, 10), Point(-0.5, 10.0))
    private val start = Position(Point(0, 0), TiltAngle.ofDegrees(0.0))

    private fun scan(sectors: Int, vararg walls: Line) =
        LidarScanner(RaysFactory()).scan(start, LidarConfiguration(sectors, 48.0, 50.0)) { walls.toList() }

    private fun measuredAngles(sectors: Int) =
        scan(sectors, wall).rays.map { Math.toDegrees(atan2(it.end.y, it.end.x)) - 90 }

    @Test
    fun `GIVEN two sectors THEN the rays go through their centres`() {
        val angles = measuredAngles(sectors = 2)

        assertEquals(-12.0, angles[0], 0.01)
        assertEquals(12.0, angles[1], 0.01)
    }

    @Test
    fun `GIVEN one sector THEN one ray goes straight ahead`() {
        assertEquals(0.0, measuredAngles(sectors = 1).single(), 0.01)
    }

    @Test
    fun `GIVEN rays that miss WHEN scanning THEN each ray keeps its own place in the list`() {
        val result = scan(4, wall)

        val hits = result.distances.map { it is DistanceToCollision.WithinMeasurement }
        assertEquals(listOf(false, false, true, true), hits)
        assertEquals(hits, result.measurements.map { it.hit != null })
        assertEquals(2, result.hits.size)
    }

    @Test
    fun `GIVEN two walls on the way THEN the nearest one is hit`() {
        val measurement = scan(1, Line(Point(-5, 20), Point(5, 20)), Line(Point(-5, 10), Point(5, 10)))
            .measurements.single()

        assertEquals(0.0, measurement.hit!!.x, 1e-9)
        assertEquals(10.0, measurement.hit!!.y, 1e-9)
        assertEquals(10.0, (measurement.distance as DistanceToCollision.WithinMeasurement).distance, 1e-9)
    }

    @Test
    fun `GIVEN wall seen from its end THEN the end is hit`() {
        val measurement = scan(1, Line(Point(0, 15), Point(0, 10))).measurements.single()

        assertEquals(0.0, measurement.hit!!.x, 1e-9)
        assertEquals(10.0, measurement.hit!!.y, 1e-9)
    }

    @Test
    fun `GIVEN wall out of range THEN nothing is measured`() {
        val measurement = scan(1, Line(Point(-5, 51), Point(5, 51))).measurements.single()

        assertNull(measurement.hit)
        assertEquals(DistanceToCollision.OutOfBound, measurement.distance)
    }

    @Test
    fun `GIVEN wall exactly at the maximum range THEN it is hit and measured`() {
        val measurement = scan(1, Line(Point(-5, 50), Point(5, 50))).measurements.single()

        assertEquals(50.0, measurement.hit!!.y, 1e-9)
        assertEquals(50.0, (measurement.distance as DistanceToCollision.WithinMeasurement).distance, 1e-9)
    }

    @Test
    fun `GIVEN any heading THEN walls are looked for in a box around all rays`() {
        for (heading in 0 until 360 step 5) {
            lateinit var box: AABBBox
            val position = Position(Point(3, -9), TiltAngle.ofDegrees(heading.toDouble()))

            val rays = LidarScanner(RaysFactory()).scan(position, LidarConfiguration(32, 160.0, 30.0)) {
                box = it
                emptyList()
            }.rays

            rays.flatMap { listOf(it.start, it.end) }.forEach {
                assertTrue(it.x in box.firstPoint.x..box.secondPoint.x && it.y in box.secondPoint.y..box.firstPoint.y)
            }
        }
    }
}
