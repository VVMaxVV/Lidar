package viewModel

import di.dataModule
import di.domainModule
import di.presenterModule
import exception.CurrentPositionNotDefinedException
import exception.GoalPointNotDefinedException
import exception.GoalTooFarException
import exception.PathNotExistException
import exception.RobotStuckException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import model.LidarConfiguration
import model.Line
import model.Location
import model.Motion
import model.Point
import model.Position
import model.TiltAngle
import model.sealedClass.Movements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import repository.LocationRepository
import useCase.MoveToGoalUseCase
import useCase.MoveUseCase
import kotlin.time.Duration

internal class SimulatorViewModelTest {
    private val viewModel = viewModel()

    private fun viewModel(overrides: Module.() -> Unit = {}) = koinApplication {
        modules(dataModule(), domainModule(), presenterModule(), module { overrides() })
    }.koin.get<SimulatorViewModel>()

    private val defaultView = LidarConfiguration(16, 48.0, 45.0)

    private fun awaitState(of: SimulatorViewModel = viewModel, condition: (SimulatorState) -> Boolean) = runBlocking {
        withTimeout(5_000) { of.state.first(condition) }
    }

    private fun withAutopilot(autopilot: suspend () -> Unit) = viewModel {
        single<MoveToGoalUseCase> {
            object : MoveToGoalUseCase {
                override suspend fun execute() = autopilot()
            }
        }
    }

    @Test
    fun `GIVEN a new view model THEN the default configuration is applied and the walls are seen`() {
        val state = awaitState { it.view != null && it.detections.isNotEmpty() }

        assertEquals(defaultView, state.view)
        assertEquals(16, state.worldRays.size)
        assertEquals(17, state.sensorRays.size)
        assertEquals(viewModel.locations.first().start, state.position)
        assertEquals(viewModel.locations.first().walls.toSet(), state.walls.toSet())
    }

    @Test
    fun `GIVEN impossible lidar parameters THEN a message is shown and the next ones work`() {
        awaitState { it.view != null }
        viewModel.setupConfiguration(0, 48.0, 50.0, 45.0)
        assertEquals(defaultView, awaitState { it.message?.text == "Incorrect lidar configuration" }.view)
        viewModel.setupConfiguration(16, 48.0, 50.0, visibleRange = 0.0)
        assertEquals(defaultView, awaitState { it.message?.id == 2L }.view)

        viewModel.setupConfiguration(8, 48.0, 50.0, 40.0)

        val state = awaitState { it.view?.sectors == 8 && it.worldRays.size == 8 }
        assertEquals(LidarConfiguration(8, 48.0, 40.0), state.view)
        // The borders of 8 sectors
        assertEquals(9, state.sensorRays.size)
    }

    @Test
    fun `GIVEN the autopilot fails unexpectedly THEN it stops and a message is shown`() {
        val failure = CompletableDeferred<Unit>()
        val viewModel = withAutopilot {
            failure.await()
            throw CurrentPositionNotDefinedException()
        }
        viewModel.toggleMoveToGoal()
        awaitState(viewModel) { it.movement == Movement.MOVING }

        failure.complete(Unit)

        awaitState(viewModel) {
            it.movement == Movement.STOPPED &&
                it.message?.text == "Unexpected error: CurrentPositionNotDefinedException"
        }
    }

    @Test
    fun `GIVEN a failing command THEN a message is shown and the next ones work`() {
        val viewModel = viewModel {
            single<MoveUseCase> {
                object : MoveUseCase {
                    override suspend fun execute(motion: Motion, elapsed: Duration) = error("broken")
                }
            }
        }

        viewModel.press(Movements.MoveForward)
        awaitState(viewModel) { it.message?.text == "Unexpected error: broken" }
        viewModel.setGoal("1", "2")

        awaitState(viewModel) { it.goal == Point(1, 2) }
    }

    @Test
    fun `GIVEN the autopilot is cancelled by itself THEN it stops without a message`() {
        val viewModel = withAutopilot { throw CancellationException() }

        viewModel.toggleMoveToGoal()
        viewModel.setGoal("1", "2")

        val state = awaitState(viewModel) { it.goal != null && it.movement == Movement.STOPPED }
        assertNull(state.message)
    }

    @Test
    fun `GIVEN a stopped autopilot ends late THEN the new one is still moving`() {
        val lastStep = CompletableDeferred<Unit>()
        var runs = 0
        val viewModel = withAutopilot {
            val first = runs++ == 0
            try {
                awaitCancellation()
            } finally {
                if (first) withContext(NonCancellable) { lastStep.await() }
            }
        }
        viewModel.toggleMoveToGoal()
        awaitState(viewModel) { it.movement == Movement.MOVING }
        viewModel.toggleMoveToGoal()
        awaitState(viewModel) { it.movement == Movement.STOPPED }
        viewModel.toggleMoveToGoal()
        awaitState(viewModel) { it.movement == Movement.MOVING }

        lastStep.complete(Unit)
        // Runs after the old job has ended, the commands are executed in order.
        viewModel.setGoal("1", "2")

        assertEquals(Movement.MOVING, awaitState(viewModel) { it.goal != null }.movement)
        viewModel.toggleMoveToGoal()
    }

    @Test
    fun `GIVEN no path to the goal THEN a message is shown and the button offers to start again`() {
        val viewModel = withAutopilot { throw PathNotExistException() }

        viewModel.toggleMoveToGoal()

        val state = awaitState(viewModel) {
            it.message?.text == "Path to goal not exist" && it.movement == Movement.STOPPED
        }
        assertEquals("Start move", state.movement.buttonText)
        assertEquals(listOf("Start move", "Stop move"), Movement.entries.map { it.buttonText })
    }

    @Test
    fun `GIVEN any known failure of the autopilot THEN its message is shown`() {
        val messages = mapOf(
            GoalPointNotDefinedException() to "Goal point not defined",
            GoalTooFarException() to "Goal is too far",
            RobotStuckException() to "Robot is stuck on the way to the goal",
        )
        messages.forEach { (failure, text) ->
            val viewModel = withAutopilot { throw failure }

            viewModel.toggleMoveToGoal()

            awaitState(viewModel) { it.message?.text == text && it.movement == Movement.STOPPED }
        }
    }

    @Test
    fun `GIVEN walls within the range THEN the measuring rays end at them`() {
        // The first location is a closed room, so every ray hits a wall.
        val state = awaitState { it.worldRays.isNotEmpty() }

        state.worldRays.forEach { ray ->
            assertTrue("$ray", ray.end.x in -10.01..10.01 && ray.end.y in -10.01..20.01)
            assertTrue("$ray", ray.start.getDistance(ray.end) < 25)
        }
    }

    @Test
    fun `GIVEN a ray that reaches no wall THEN it has its full length`() {
        viewModel.setupConfiguration(1, 48.0, 5.0, 45.0)

        val ray = awaitState { it.worldRays.size == 1 }.worldRays.single()

        assertEquals(5.0, ray.start.getDistance(ray.end), 1e-9)
    }

    @Test
    fun `GIVEN a switched location THEN the robot starts where it says and only its walls are shown`() {
        val room = viewModel.locations.first()
        val other = room.copy(
            name = "other",
            walls = listOf(Line(Point(90, 120), Point(110, 120))),
            start = Position(Point(100, 100), TiltAngle.ofDegrees(0.0)),
        )
        viewModel.setGoal("0", "5")
        viewModel.press(Movements.MoveForward)
        awaitState { it.goal != null && it.trajectory.isNotEmpty() }

        viewModel.setLocation(other)

        val state = awaitState { state ->
            state.position == other.start &&
                state.goal == null &&
                state.trajectory.isEmpty() &&
                state.walls == other.walls &&
                state.worldRays.all { it.start == other.start.currentCoordinates }
        }
        assertEquals(16, state.detections.size)
        state.worldRays.forEach { assertEquals(120.0, it.end.y, 1e-9) }
    }

    @Test
    fun `GIVEN own locations THEN the first one is selected with its start position`() {
        val start = Position(Point(3, 4), TiltAngle.ofDegrees(90.0))
        val location = Location("own", listOf(Line(Point(-20, -20), Point(-20, 20))), start)
        val viewModel = viewModel {
            single<LocationRepository> {
                object : LocationRepository {
                    override fun getLocations() = listOf(location)
                }
            }
        }

        assertEquals(listOf(location), viewModel.locations)
        awaitState(viewModel) { it.position == start && it.walls == location.walls }
    }
}
