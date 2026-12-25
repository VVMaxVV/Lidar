package viewModel

import di.dataModule
import di.domainModule
import di.presenterModule
import exception.CurrentPositionNotDefinedException
import exception.PathNotExistException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import model.LidarConfiguration
import model.Point
import model.sealedClass.Movements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import useCase.MoveToGoalUseCase
import useCase.MoveUseCase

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
                    override suspend fun execute(movements: Movements) = error("broken")
                }
            }
        }

        viewModel.move(Movements.MoveForward)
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
}
