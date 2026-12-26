package useCase

import exception.GoalTooFarException
import exception.PathNotExistException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import model.LidarConfiguration
import model.Motion
import model.PathAlgorithm
import model.Point
import model.Robot
import model.headingTo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** The autopilot with the real locations and repositories, in virtual time. */
@RunWith(Parameterized::class)
internal class MoveToGoalTest(private val algorithm: PathAlgorithm) {
    private val simulator = Simulator(algorithm)

    /** Drives and checks that the robot is at the goal and has not touched anything. */
    private suspend fun assertReached(goal: Point) {
        simulator.drive(goal)

        assertEquals(goal, simulator.point)
        assertEquals(simulator.position, simulator.scans.last())
        simulator.checkSteps()
    }

    @Test
    fun `GIVEN gap in a wall THEN the robot passes it with its size`() = simulator.run {
        simulator.start(THIRD, Point(0, 0))

        assertReached(Point(-15, 0))
    }

    @Test
    fun `GIVEN start between cells THEN the robot does not keep the offset next to walls`() = simulator.run {
        simulator.start(THIRD, Point(9.45, 5.55), 90.0)

        assertReached(Point(5, 9))
    }

    @Test
    fun `GIVEN goal between cells THEN the robot stops at the goal itself`() = simulator.run {
        simulator.start(THIRD, Point(0, 0))

        assertReached(Point(3.3, -4.6))
    }

    @Test
    fun `GIVEN robot so close to a wall that it is in the cell of the wall THEN it goes around the wall`() {
        // Looking at the wall, along it, and away from it
        for (heading in listOf(90.0, 0.0, 270.0)) {
            simulator.run {
                simulator.start(THIRD, Point(-9.6, 0.0), heading)

                assertReached(Point(-15, 0))
            }
        }
    }

    @Test
    fun `GIVEN robot in a corner of two walls THEN it gets out`() = simulator.run {
        simulator.start(THIRD, Point(9.6, -9.7), 200.0)

        assertReached(Point(0, 0))
    }

    @Test
    fun `GIVEN robot on a wall THEN it turns there and leaves`() = simulator.run {
        simulator.start(SECOND, Point(0, 7))

        simulator.drive(Point(0, 0))

        assertEquals(Point(0, 0), simulator.point)
    }

    @Test
    fun `GIVEN goal on a wall THEN there is no path`() {
        assertThrows(PathNotExistException::class.java) {
            simulator.run {
                simulator.start(SECOND, Point(0, 0))
                simulator.drive(Point(0, 7))
            }
        }
    }

    @Test
    fun `GIVEN large location that is not known yet THEN the robot finds a way to every part of it`() {
        val goals = listOf(
            // The corners
            Point(-85, 85),
            Point(85, 85),
            Point(85, -85),
            Point(-85, -85),
            // On the other sides of the walls around the start, the last one is the longest search for a way
            Point(20, 5),
            Point(15, -5),
            Point(-87, 22),
            // Inside the room below the start, and beside a wall in it
            Point(0, -30),
            Point(15, -15),
            // Dead ends and passages between boxes
            Point(-55, 85),
            Point(-35, -85),
            Point(65, 70),
            Point(75, 85),
            Point(80, 15),
        )
        for (goal in goals) {
            simulator.run {
                simulator.start(FOURTH, Point(0, 0))

                assertReached(goal)

                // Even the longest way is remembered from its beginning
                assertEquals(Point(0, 0), simulator.trajectory.first())
            }
        }
    }

    @Test
    fun `GIVEN goal in a closed room of a large location THEN there is no path`() {
        // A box, and a room at the outer wall, which has to be seen first
        for (goal in listOf(Point(42, 65), Point(-10, 70))) {
            assertThrows(PathNotExistException::class.java) {
                simulator.run {
                    simulator.start(FOURTH, Point(0, 0))
                    simulator.drive(goal)
                }
            }
            simulator.checkSteps()
        }
    }

    @Test
    fun `GIVEN goal that is too far to search THEN it is told`() {
        assertThrows(GoalTooFarException::class.java) {
            simulator.run {
                simulator.start(FIRST, Point(0, 0))
                simulator.drive(Point(100_000, 100_000))
            }
        }
    }

    @Test
    fun `GIVEN wall that the lidar does not see THEN the robot remembers where it was stopped`() {
        val settings = listOf(
            null,
            LidarConfiguration(1, 16.0, 1.0),
            LidarConfiguration(2, 160.0, 50.0),
        )
        for (lidar in settings) {
            simulator.run {
                simulator.start(SECOND, Point(0, 0), lidar = lidar)

                simulator.drive(Point(0, 12))

                assertEquals(Point(0, 12), simulator.point)
                simulator.checkSteps()
            }
        }
    }

    @Test
    fun `GIVEN wall seen from its end THEN its end is found by touch`() {
        // An even number of rays has none in the middle, and the first wall is exactly there
        for (location in listOf(SECOND, THIRD)) {
            for (goal in listOf(Point(-9, -9), Point(-9, 9), Point(5, 0), Point(3, 10), Point(0, 19))) {
                simulator.run {
                    simulator.start(location, Point(7, 7), 90.0)

                    assertReached(goal)
                }
            }
        }
        simulator.run {
            simulator.start(THIRD, Point(-10, 12))

            assertReached(Point(-16, -1))
        }
    }

    @Test
    fun `GIVEN wall that comes into range on the way THEN the robot turns before it reaches the wall`() =
        simulator.run {
            // The wall is at y = 7
            simulator.start(SECOND, Point(0, 0), lidar = LidarConfiguration(16, 48.0, 5.0))

            assertReached(Point(0, 12))

            val nearest = simulator.steps.filter { it.to.point.x < 5 && it.to.point.y < 7 }.maxOf { it.to.point.y }
            assertTrue("y = $nearest", nearest in 1.0..6.3)
            assertTrue("${simulator.searches} searches", simulator.searches < 25)
        }

    @Test
    fun `GIVEN nothing new on the way THEN the path is planned once`() = simulator.run {
        simulator.start(FIRST, Point(0, 0))

        assertReached(Point(8, 15))

        assertEquals(1, simulator.searches)
    }

    @Test
    fun `GIVEN known map THEN the robot does not stop at corners and slows down before the goal`() = simulator.run {
        simulator.start(THIRD, Point(0, 0))
        simulator.drive(Point(-15, 0))
        simulator.drive(Point(0, 0))
        val before = simulator.steps.size
        simulator.drive(Point(-15, 0))

        val steps = simulator.steps.drop(before)
        // At the start it turns to the first point, the last steps are the end of the way
        val onTheWay = steps.dropWhile { it.speed < Robot.SPEED / 2 }.dropLast(8)
        assertTrue("${onTheWay.minOf { it.speed }}", onTheWay.all { it.speed > 0.5 })
        assertTrue("${onTheWay.maxOf { it.speed }}", onTheWay.any { it.speed > Robot.SPEED - 1e-6 })
        assertTrue("${steps[steps.size - 3].speed}", steps[steps.size - 3].speed < Robot.SPEED / 2)
        // Goes diagonally
        assertTrue(steps.any { it.speed > 9 && it.to.position.currentTiltAngle.degrees % 90 in 10.0..80.0 })
    }

    @Test
    fun `GIVEN goal at the side THEN the robot turns while it drives`() = simulator.run {
        simulator.start(FIRST, Point(0, 0))
        val goal = Point(8, 8)

        assertReached(goal)

        val curve = simulator.steps.takeWhile { it.turn > 0.1 }
        assertTrue(curve.isNotEmpty() && curve.all { it.distance > 0 })
        assertTrue(simulator.steps.size * 0.016 < 2)
        // Straight to the goal after the curve
        val aimed = simulator.steps[curve.size].to
        assertEquals(0.0, aimed.position.currentTiltAngle.turnTo(aimed.point.headingTo(goal)), 1.0)
    }

    @Test
    fun `GIVEN goal changed on the way THEN the robot goes to the new one`() = simulator.run {
        simulator.start(FIRST, Point(0, 0))
        val drive = launch { simulator.drive(Point(0, 15)) }
        delay(500.milliseconds)

        simulator.setGoal(Point(0, -8))
        drive.join()

        assertEquals(Point(0, -8), simulator.point)
        assertTrue(simulator.steps.maxOf { it.to.point.y } < 8)
    }

    @Test
    fun `GIVEN cancelled drive THEN the robot stands still and has scanned from there`() = simulator.run {
        simulator.start(FIRST, Point(0, 0))
        val drive = launch { simulator.drive(Point(0, 15)) }
        delay(500.milliseconds)
        val position = simulator.position

        drive.cancel()
        delay(5.seconds)

        assertTrue(position.currentCoordinates.y > 1)
        assertEquals(position, simulator.position)
        assertEquals(position, simulator.scans.last())
    }

    @Test
    fun `GIVEN robot moved by hand after a drive THEN the next drive starts from there`() = simulator.run {
        simulator.start(SECOND, Point(0, 0))
        simulator.drive(Point(5, 0))
        simulator.hold(Motion(forward = 0.3, left = 1.0, turn = 0.5), 700.milliseconds)

        assertReached(Point(0, 12))
    }

    @Test
    fun `GIVEN drive around walls THEN the planned path always leads to the goal and is gone there`() = simulator.run {
        simulator.start(THIRD, Point(0, 0))
        val goal = Point(-15, 0)

        assertReached(goal)

        val paths = simulator.plannedPaths
        assertTrue("$paths", paths.all { it.last() == goal })
        assertTrue("$paths", paths.any { it.size > 1 } && paths.last() == listOf(goal))
        // It changes only with a new plan or a passed point, not with every step
        assertTrue("${paths.size} of ${simulator.steps.size}", paths.size < simulator.steps.size / 3)
        assertEquals(emptyList<Point>(), simulator.plannedPath)
    }

    @Test
    fun `GIVEN goal changed on the way THEN the planned path leads to the new one until the drive is cancelled`() =
        simulator.run {
            simulator.start(FIRST, Point(0, 0))
            val drive = launch { simulator.drive(Point(0, 15)) }
            delay(500.milliseconds)
            assertEquals(listOf(Point(0, 15)), simulator.plannedPath)

            simulator.setGoal(Point(0, -8))
            delay(500.milliseconds)
            assertEquals(Point(0, -8), simulator.plannedPath.last())
            drive.cancel()
            drive.join()

            assertEquals(emptyList<Point>(), simulator.plannedPath)
        }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun algorithms() = PathAlgorithm.entries
    }
}
