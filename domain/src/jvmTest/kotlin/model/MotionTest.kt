package model

import org.junit.Assert.assertEquals
import org.junit.Test

private const val TICK = 0.016

internal class MotionTest {
    private val start = Position(Point(1, 2), TiltAngle.ofDegrees(90.0))

    private fun assertMoved(dx: Double, dy: Double, motion: Motion) {
        val point = motion.moveFreely(start, 0.1).currentCoordinates
        assertEquals(dx, point.x - 1, 1e-9)
        assertEquals(dy, point.y - 2, 1e-9)
    }

    @Test
    fun `GIVEN robot that looks along the X axis to the left THEN every direction is seen from it`() {
        assertMoved(-1.0, 0.0, Motion(forward = 1.0))
        assertMoved(0.5, 0.0, Motion(forward = -0.5))
        assertMoved(0.0, -1.0, Motion(left = 1.0))
        assertMoved(0.0, 1.0, Motion(left = -1.0))
        assertMoved(0.0, 0.0, Motion())
    }

    @Test
    fun `GIVEN diagonal THEN it is not faster`() {
        for (left in listOf(-1.0, 1.0)) {
            val moved = Motion(forward = 1.0, left = left).moveFreely(start, 0.1)
            assertEquals(Robot.SPEED * 0.1, moved.currentCoordinates.getDistance(start.currentCoordinates), 1e-9)
        }
    }

    @Test
    fun `GIVEN turn without driving THEN the robot stays where it is`() {
        val turned = Motion(turn = -0.5).moveFreely(start, 0.1)

        assertEquals(start.currentCoordinates, turned.currentCoordinates)
        assertEquals(90 - Robot.ANGULAR_SPEED * 0.05, turned.currentTiltAngle.degrees, 1e-9)
    }

    @Test
    fun `GIVEN driving and turning at the same time THEN it is a circle`() {
        var position = start
        val radius = Robot.SPEED / Math.toRadians(Robot.ANGULAR_SPEED)
        val centre = start.currentCoordinates.movedBy(0.0, -radius)
        val time = 360 / Robot.ANGULAR_SPEED
        repeat((time / TICK).toInt()) {
            position = Motion(forward = 1.0, turn = 1.0).moveFreely(position, TICK)
            assertEquals(radius, position.currentCoordinates.getDistance(centre), 0.002)
        }

        assertEquals(0.0, position.currentCoordinates.getDistance(start.currentCoordinates), 1e-6)
    }

    @Test
    fun `GIVEN target THEN the shortest turn to it is found`() {
        val point = start.currentCoordinates

        assertEquals(0.0, start.turnTo(point.movedBy(-3.0, 0.0)), 1e-9)
        assertEquals(-90.0, start.turnTo(point.movedBy(0.0, 3.0)), 1e-9)
        assertEquals(45.0, start.turnTo(point.movedBy(-1.0, -1.0)), 1e-9)
        assertEquals(20.0, TiltAngle.ofDegrees(350.0).turnTo(TiltAngle.ofDegrees(10.0)), 1e-9)
        assertEquals(-20.0, TiltAngle.ofDegrees(10.0).turnTo(TiltAngle.ofDegrees(350.0)), 1e-9)
    }
}
