package ui

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import di.dataModule
import di.domainModule
import di.presenterModule
import model.LidarConfiguration
import org.junit.Rule
import org.junit.Test
import org.koin.dsl.koinApplication
import viewModel.SimulatorViewModel

internal class LidarParametersPanelTest {
    @get:Rule
    val rule = createComposeRule()

    private val viewModel = koinApplication { modules(dataModule(), domainModule(), presenterModule()) }
        .koin.get<SimulatorViewModel>()

    @Test
    fun `GIVEN zero in every counter THEN the smallest possible configuration is set`() {
        rule.setContent { LidarParametersPanel(viewModel) }

        val fields = rule.onAllNodes(hasSetTextAction())
        repeat(4) { fields[it].performTextReplacement("0") }
        rule.onNodeWithText("Set config").performClick()

        rule.waitUntil(5_000) { viewModel.state.value.view == LidarConfiguration(1, 16.0, 1.0) }
    }
}
