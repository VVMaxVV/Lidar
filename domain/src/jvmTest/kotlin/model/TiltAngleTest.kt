package model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal class TiltAngleTest {
    @Test
    fun `GIVEN any angle THEN it is normalised to one turn`() {
        mapOf(
            0.0 to 0.0,
            360.0 to 0.0,
            -360.0 to 0.0,
            725.0 to 5.0,
            -5.0 to 355.0,
            -0.0 to 0.0,
        ).forEach { (given, expected) ->
            assertEquals(expected, TiltAngle.ofDegrees(given).degrees, 0.0)
            assertEquals(TiltAngle.ofDegrees(expected), TiltAngle.ofDegrees(given))
        }
    }

    @Test
    fun `GIVEN tiny negative angle THEN it stays below 360`() {
        assertTrue(TiltAngle.ofDegrees(-1e-20).degrees in 0.0..<360.0)
    }

    @Test
    fun `GIVEN equal coordinates and angles THEN the positions are equal`() {
        val position = Position(Point(1, 2), TiltAngle.ofDegrees(5.0))

        assertEquals(position, Position(Point(1, 2), TiltAngle.ofDegrees(0.0)).rotatedBy(365.0))
    }
}
