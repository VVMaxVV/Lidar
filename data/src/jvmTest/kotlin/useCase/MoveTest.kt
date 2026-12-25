package useCase

import exception.CurrentPositionNotDefinedException
import kotlinx.coroutines.runBlocking
import model.Motion
import model.Point
import model.Robot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val FORWARD = Motion(forward = 1.0)
private val LEFT = Motion(left = 1.0)

/** Manual driving with the real locations and repositories. */
internal class MoveTest {
    private val simulator = Simulator()

    private fun assertAt(x: Double, y: Double) {
        assertEquals(x, simulator.point.x, 0.001)
        assertEquals(y, simulator.point.y, 0.001)
    }

    @Test
    fun `GIVEN robot at the end of a wall WHEN driving along its line THEN it stops in front of the wall`() =
        simulator.run {
            simulator.start(THIRD, Point(9, 7))

            simulator.hold(LEFT, 2.seconds)

            // The end of the wall is at (6, 7)
            assertAt(6 + Robot.RADIUS, 7.0)
            simulator.checkSteps()
        }

    @Test
    fun `GIVEN way longer than any fixed zone THEN a wall far from the robot blocks it`() = simulator.run {
        simulator.start(THIRD, Point(0, 0))

        val isMovePossible = simulator.koin.get<IsMovePossibleUseCase>()
        assertFalse(isMovePossible.execute(Point(-15, 0)))
        assertFalse(isMovePossible.execute(Point(30, 0)))
        assertTrue(isMovePossible.execute(Point(-9, 0)))
    }

    @Test
    fun `GIVEN way that touches the end of a wall with the side of the robot THEN it is blocked`() = simulator.run {
        // The end of the wall is at (6, 7)
        simulator.start(THIRD, Point(6.3, 6.0))
        simulator.hold(FORWARD, 1.seconds)
        assertAt(6.3, 7 - sqrt(Robot.RADIUS * Robot.RADIUS - 0.3 * 0.3))

        simulator.start(THIRD, Point(6.5, 6.0))
        simulator.hold(FORWARD, 1.seconds)
        assertTrue(simulator.point.y > 10)
    }

    @Test
    fun `GIVEN robot stopped by a wall THEN it can drive along the wall and away from it`() = simulator.run {
        simulator.start(FIRST, Point(5, 0), 90.0)
        simulator.hold(FORWARD, 3.seconds)
        assertAt(-10 + Robot.RADIUS, 0.0)

        simulator.hold(LEFT, 200.milliseconds)
        assertEquals(-10 + Robot.RADIUS, simulator.point.x, 0.001)
        assertTrue(simulator.point.y < -1.8)
        simulator.hold(Motion(forward = -1.0), 200.milliseconds)
        assertTrue(simulator.point.x > -8)
        simulator.checkSteps()
    }

    @Test
    fun `GIVEN one step THEN it tells how far the robot has moved and what has stopped it`() = simulator.run {
        // The wall is at x = 10
        simulator.start(FIRST, Point(9.4, 0.0), 270.0)
        val move = simulator.koin.get<MoveUseCase>()

        val along = move.execute(LEFT, 10.milliseconds)
        assertEquals(Robot.SPEED * 0.01, along.distance, 1e-9)
        assertNull(along.contact)

        val blocked = move.execute(FORWARD, 50.milliseconds)
        assertEquals(0.2, blocked.distance, 0.001)
        assertEquals(0.0, blocked.contact!!.getDistance(Point(10.0, 0.1)), 1e-9)
        assertEquals(0.0, move.execute(FORWARD, 50.milliseconds).distance, 0.001)
    }

    @Test
    fun `GIVEN robot against a wall THEN it can still turn there`() = simulator.run {
        // The wall is at x = 10
        simulator.start(FIRST, Point(10 - Robot.RADIUS, 0.0), 270.0)

        val result = simulator.koin.get<MoveUseCase>().execute(Motion(forward = 1.0, turn = 1.0), 50.milliseconds)

        assertEquals(0.0, result.distance, 0.001)
        assertEquals(270 + Robot.ANGULAR_SPEED * 0.05, simulator.position.currentTiltAngle.degrees, 1e-6)
    }

    @Test
    fun `GIVEN no position THEN a move and its check are refused`() {
        val koin = simulator.koin

        assertThrows(CurrentPositionNotDefinedException::class.java) {
            runBlocking { koin.get<MoveUseCase>().execute(FORWARD, 50.milliseconds) }
        }
        assertThrows(CurrentPositionNotDefinedException::class.java) {
            runBlocking { koin.get<IsMovePossibleUseCase>().execute(Point(1, 0)) }
        }
    }

    @Test
    fun `GIVEN steady motion THEN every step is as long as its time`() = simulator.run {
        simulator.start(FIRST, Point(0, 0))

        simulator.hold(Motion(forward = 1.0, left = 1.0, turn = 1.0), 1.seconds)

        assertTrue("${simulator.steps.size} steps", simulator.steps.size in 55..65)
        simulator.steps.forEach {
            // A diagonal is not faster
            assertEquals(Robot.SPEED, it.speed, 1e-6)
            assertEquals(Robot.ANGULAR_SPEED, it.turn / it.seconds, 1e-6)
        }
    }

    @Test
    fun `GIVEN moving robot THEN it scans by distance and once more where it stops`() = simulator.run {
        simulator.start(FIRST, Point(0, 0))

        simulator.hold(FORWARD, 1005.milliseconds)

        // 10 units, a scan every 0.5
        assertTrue("${simulator.scans.size} scans", simulator.scans.size in 15..21)
        assertEquals(simulator.position, simulator.scans.last())

        simulator.scans.clear()
        simulator.hold(Motion(turn = 1.0), 500.milliseconds)
        // 90 degrees, a scan every 5
        assertTrue("${simulator.scans.size} scans", simulator.scans.size in 13..19)
        assertEquals(simulator.position, simulator.scans.last())
    }

    @Test
    fun `GIVEN robot that does not move THEN it does not scan`() = simulator.run {
        simulator.start(FIRST, Point(0, 0))
        simulator.hold(FORWARD, 3.seconds)
        simulator.scans.clear()

        simulator.hold(FORWARD, 1.seconds)

        // The last hundredths of a unit in front of the wall
        assertTrue("${simulator.scans.size} scans", simulator.scans.size <= 1)
        simulator.hold(Motion(), 1.seconds)
        assertTrue("${simulator.scans.size} scans", simulator.scans.size <= 1)
    }

    @Test
    fun `GIVEN rotations and a blocked robot THEN they do not push the trail out of the trajectory`() = simulator.run {
        simulator.start(FIRST, Point(0, 0))
        simulator.hold(FORWARD, 500.milliseconds)
        val trail = simulator.trajectory

        simulator.hold(Motion(turn = 1.0), 10.seconds)

        assertEquals(trail, simulator.trajectory)
        assertEquals(Point(0, 0), trail.first())
        assertTrue(trail.last().getDistance(simulator.point) < 0.5)
        trail.zipWithNext { from, to -> assertEquals(0.5, from.getDistance(to), 0.17) }

        simulator.hold(FORWARD, 5.seconds)
        val atWall = simulator.trajectory
        simulator.hold(FORWARD, 5.seconds)
        assertEquals(atWall, simulator.trajectory)
    }

    @Test
    fun `GIVEN cleared trajectory THEN the new one starts where the robot is`() = simulator.run {
        simulator.start(FIRST, Point(0, 0))
        simulator.hold(FORWARD, 500.milliseconds)
        val point = simulator.point

        simulator.koin.get<ClearTrajectoryUseCase>().execute()
        simulator.hold(FORWARD, 500.milliseconds)

        assertEquals(point, simulator.trajectory.first())
        assertTrue(simulator.trajectory.size > 5)
    }

    @Test
    fun `GIVEN long drive THEN the trajectory holds more than 200 units of it`() = simulator.run {
        simulator.start(FIRST, Point(0, 0))

        simulator.hold(Motion(forward = 1.0, turn = 1.0), 40.seconds)

        val length = simulator.trajectory.zipWithNext { from, to -> from.getDistance(to) }.sum()
        assertTrue("$length units", length > 200)
        assertTrue(abs(simulator.trajectory.last().getDistance(simulator.point)) < 0.5)
    }
}
