package viewModel

import di.dataModule
import di.domainModule
import di.presenterModule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import model.Point
import model.Position
import model.Robot
import model.sealedClass.Movements.MoveBackward
import model.sealedClass.Movements.MoveForward
import model.sealedClass.Movements.MoveLeft
import model.sealedClass.Movements.RotateClockwise
import model.sealedClass.Movements.RotateCounterclockwise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import repository.LidarDataRepository
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** The real application without the window, in virtual time. The robot starts at (0, 0) and looks up. */
internal class DrivingTest {
    private val scheduler = TestCoroutineScheduler()
    private val koin = koinApplication {
        modules(
            dataModule(),
            domainModule(),
            presenterModule(),
            module {
                single<TimeSource> { scheduler.timeSource }
                single<CoroutineDispatcher> { StandardTestDispatcher(scheduler) }
            },
        )
    }.koin
    private val viewModel = koin.get<SimulatorViewModel>()

    private val state get() = viewModel.state.value
    private val position get() = state.position!!
    private val point get() = position.currentCoordinates
    private val scanned get() = koin.get<LidarDataRepository>().getScanResult().value.position

    private fun wait(duration: Duration) {
        scheduler.advanceTimeBy(duration)
        scheduler.runCurrent()
    }

    /** Ends only if nothing is left to do, so no loop is running. */
    private fun waitUntilIdle() = scheduler.advanceUntilIdle()

    @Before
    fun setUp() = waitUntilIdle()

    @Test
    fun `GIVEN held key THEN the robot drives until it is released`() {
        viewModel.press(MoveForward)
        wait(1.seconds)
        assertEquals(Robot.SPEED, point.y, 0.5)

        viewModel.release(MoveForward)
        wait(20.milliseconds)
        val stop = position
        waitUntilIdle()

        assertEquals(stop, position)
        assertEquals(stop, scanned)
        assertEquals(Point(0, 0), state.trajectory.first())
    }

    @Test
    fun `GIVEN short tap THEN the robot moves a little`() {
        viewModel.press(MoveForward)
        viewModel.release(MoveForward)
        waitUntilIdle()
        assertTrue("$point", point.y in 0.3..1.0)

        viewModel.press(RotateCounterclockwise)
        viewModel.release(RotateCounterclockwise)
        waitUntilIdle()
        assertTrue("$position", position.currentTiltAngle.degrees in 5.0..15.0)
        assertEquals(position, scanned)
    }

    @Test
    fun `GIVEN second tap during the first one THEN it is not lost`() {
        viewModel.press(MoveForward)
        viewModel.release(MoveForward)
        wait(20.milliseconds)

        viewModel.press(MoveForward)
        wait(500.milliseconds)

        assertTrue("$point", point.y > 4)
        viewModel.releaseAll()
        waitUntilIdle()
    }

    @Test
    fun `GIVEN driving and turning keys together THEN the robot drives along a curve`() {
        viewModel.press(MoveForward)
        viewModel.press(RotateClockwise)
        wait(500.milliseconds)

        assertTrue("$point", point.x > 2 && point.y > 2)
        assertEquals(360 - Robot.ANGULAR_SPEED / 2, position.currentTiltAngle.degrees, 5.0)

        // One key less, the other one goes on
        viewModel.release(RotateClockwise)
        wait(20.milliseconds)
        val heading = position.currentTiltAngle
        val before = point
        wait(200.milliseconds)
        assertEquals(heading, position.currentTiltAngle)
        assertTrue(point.getDistance(before) > 1)
        viewModel.releaseAll()
        waitUntilIdle()
    }

    @Test
    fun `GIVEN opposite keys THEN they cancel each other`() {
        val start = position
        listOf(MoveForward, MoveBackward, RotateClockwise, RotateCounterclockwise).forEach(viewModel::press)
        wait(1.seconds)
        assertEquals(start, position)

        viewModel.release(MoveBackward)
        wait(500.milliseconds)
        assertTrue("$point", point.y > 4)
        viewModel.releaseAll()
        waitUntilIdle()
    }

    @Test
    fun `GIVEN held keys WHEN all are released at once THEN the robot stops at once`() {
        viewModel.press(MoveForward)
        viewModel.press(MoveLeft)
        wait(300.milliseconds)
        val stop = position

        viewModel.releaseAll()
        waitUntilIdle()

        assertEquals(stop, position)
        assertEquals(stop, scanned)
    }

    @Test
    fun `GIVEN running autopilot WHEN a key is pressed THEN the manual control takes over`() {
        viewModel.setGoal("0", "15")
        viewModel.toggleMoveToGoal()
        wait(500.milliseconds)
        assertEquals(Movement.MOVING, state.movement)
        val before = point

        viewModel.press(MoveBackward)
        wait(300.milliseconds)

        assertEquals(Movement.STOPPED, state.movement)
        assertTrue("$before -> $point", point.y < before.y - 2)
        viewModel.release(MoveBackward)
        waitUntilIdle()
        assertTrue("$before -> $point", point.y < before.y - 2)
        assertNull(viewModel.message.value)
    }

    @Test
    fun `GIVEN held key WHEN the autopilot is started THEN only the autopilot drives`() {
        viewModel.press(MoveBackward)
        wait(300.milliseconds)
        viewModel.setGoal("0", "15")

        viewModel.toggleMoveToGoal()
        waitUntilIdle()

        assertEquals(Point(0, 15), point)
        assertEquals("Destination reached", viewModel.message.value?.text)
        assertEquals(Movement.STOPPED, state.movement)
    }

    @Test
    fun `GIVEN running autopilot WHEN it is stopped THEN the robot stands still at once`() {
        viewModel.setGoal("0", "15")
        viewModel.toggleMoveToGoal()
        wait(500.milliseconds)
        val stop = position

        viewModel.toggleMoveToGoal()
        waitUntilIdle()

        assertEquals(stop, position)
        assertEquals(stop, scanned)
        assertEquals(Movement.STOPPED, state.movement)
        assertNull(viewModel.message.value)
    }

    @Test
    fun `GIVEN autopilot started again right after a stop THEN the new drive reaches the goal`() {
        viewModel.setGoal("0", "15")
        viewModel.toggleMoveToGoal()
        wait(500.milliseconds)

        viewModel.toggleMoveToGoal()
        viewModel.toggleMoveToGoal()
        wait(100.milliseconds)
        assertEquals(Movement.MOVING, state.movement)
        waitUntilIdle()

        assertEquals(Point(0, 15), point)
        assertEquals(1L, viewModel.message.value?.id)
    }

    @Test
    fun `GIVEN goal changed on the way THEN the robot arrives at the marker`() {
        viewModel.setGoal("0", "15")
        viewModel.toggleMoveToGoal()
        wait(500.milliseconds)

        viewModel.setGoal("0", "-8")
        waitUntilIdle()

        assertEquals(state.goal, point)
        assertEquals("Destination reached", viewModel.message.value?.text)
    }

    @Test
    fun `GIVEN location switched on the way THEN nothing of the old drive is left`() {
        val location = viewModel.locations[1].let { it.copy(start = Position(Point(3, 3), it.start.currentTiltAngle)) }
        for (start in listOf({ viewModel.toggleMoveToGoal() }, { viewModel.press(MoveForward) })) {
            viewModel.setGoal("0", "15")
            start()
            wait(300.milliseconds)
            assertNotEquals(location.start, position)

            viewModel.setLocation(location)
            waitUntilIdle()

            assertEquals(location.start, position)
            assertEquals(location.start, scanned)
            assertTrue(state.trajectory.isEmpty())
            assertNull(state.goal)
            assertEquals(Movement.STOPPED, state.movement)
            assertEquals(location.walls.toSet(), state.walls.toSet())
        }
        viewModel.press(MoveForward)
        viewModel.release(MoveForward)
        waitUntilIdle()
        assertEquals(Point(3, 3), state.trajectory.first())
    }

    @Test
    fun `GIVEN trajectory cleared on the way THEN it goes on from the robot`() {
        viewModel.press(MoveForward)
        wait(500.milliseconds)
        val before = point

        viewModel.clearTrajectory()
        wait(500.milliseconds)
        viewModel.releaseAll()
        waitUntilIdle()

        assertEquals(before, state.trajectory.first())
        assertTrue("${state.trajectory}", state.trajectory.size > 5)
    }

    @Test
    fun `GIVEN moving robot THEN the measuring rays belong to the last scan`() {
        viewModel.press(MoveForward)
        repeat(30) {
            wait(16.milliseconds)
            val origin = state.worldRays.map { it.start }.distinct().single()
            assertEquals(scanned!!.currentCoordinates, origin)
            assertTrue(origin.getDistance(point) < 0.5)
        }
        viewModel.releaseAll()
        waitUntilIdle()
        assertEquals(point, state.worldRays.first().start)
    }
}
