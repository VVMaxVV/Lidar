package viewModel

import di.dataModule
import di.domainModule
import di.presenterModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import model.LidarConfiguration
import org.junit.Assert.assertEquals
import org.junit.Test
import org.koin.dsl.koinApplication

internal class SimulatorViewModelTest {
    private val viewModel = koinApplication { modules(dataModule(), domainModule(), presenterModule()) }
        .koin.get<SimulatorViewModel>()

    private val defaultView = LidarConfiguration(16, 48.0, 45.0)

    private fun awaitState(condition: (SimulatorState) -> Boolean) = runBlocking {
        withTimeout(5_000) { viewModel.state.first(condition) }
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
}
