package viewModel

import di.dataModule
import di.domainModule
import di.presenterModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import model.LidarConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.koin.dsl.koinApplication

internal class SimulatorViewModelTest {
    private val viewModel = koinApplication { modules(dataModule(), domainModule(), presenterModule()) }
        .koin.get<SimulatorViewModel>()

    private fun awaitState(condition: (SimulatorState) -> Boolean) = runBlocking {
        withTimeout(5_000) { viewModel.state.first(condition) }
    }

    @Test
    fun `GIVEN impossible lidar parameters THEN a message is shown and the next ones work`() {
        viewModel.setupConfiguration(0, 48.0, 50.0, 45.0)
        assertNull(awaitState { it.message?.text == "Incorrect lidar configuration" }.view)
        viewModel.setupConfiguration(16, 48.0, 50.0, visibleRange = 0.0)
        assertNull(awaitState { it.message?.id == 2L }.view)

        viewModel.setupConfiguration(16, 48.0, 50.0, 45.0)

        val state = awaitState { it.view != null && it.worldRays.isNotEmpty() }
        assertEquals(LidarConfiguration(16, 48.0, 45.0), state.view)
        assertEquals(16, state.worldRays.size)
        // The borders of 16 sectors
        assertEquals(17, state.sensorRays.size)
    }
}
