package ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import di.dataModule
import di.domainModule
import di.presenterModule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import model.LidarConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import viewModel.SimulatorViewModel

internal class LidarParametersPanelTest {
    @get:Rule
    val rule = createComposeRule()

    private val scheduler = TestCoroutineScheduler()
    private val viewModel = koinApplication {
        modules(
            dataModule(),
            domainModule(),
            presenterModule(),
            module { single<CoroutineDispatcher> { StandardTestDispatcher(scheduler) } },
        )
    }.koin.get<SimulatorViewModel>()

    @Test
    fun `GIVEN zero in every counter THEN the smallest possible configuration is set`() {
        rule.setContent { LidarParametersPanel(viewModel) }

        val fields = rule.onAllNodes(hasSetTextAction())
        repeat(4) { fields[it].performTextReplacement("0") }
        rule.onNodeWithText("Set config").performClick()

        rule.waitForIdle()
        scheduler.runCurrent()
        assertEquals(LidarConfiguration(1, 16.0, 1.0), viewModel.state.value.view)
    }

    @Test
    fun `GIVEN a screen reader THEN every control of a counter is named after its row`() {
        rule.setContent { LidarParametersPanel(viewModel) }

        val fields = rule.onAllNodes(hasSetTextAction())
        val labels = listOf("Number of sectors", "Fov", "Visible ray length", "Measured ray length")
        labels.forEachIndexed { index, label ->
            fields[index].assert(hasContentDescription(label))
            rule.onNodeWithContentDescription("Decrement $label").assertExists()
            rule.onNodeWithContentDescription("Increment $label").assertExists()
        }
    }

    @Test
    fun `GIVEN the narrowest panel THEN the longest value of a counter is fully visible`() {
        rule.setContent {
            // The panel is never narrower than this
            MaterialTheme { Box(Modifier.width(360.dp)) { LidarParametersPanel(viewModel) } }
        }
        val fields = rule.onAllNodes(hasSetTextAction())

        // The visible and the measured ray length have the same highest value
        listOf(2, 3).forEach {
            fields[it].performTextReplacement("150.00")

            val node = fields[it].fetchSemanticsNode()
            val results = mutableListOf<TextLayoutResult>()
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            val needed = results.single().getLineRight(0)
            // A material text field keeps 16 dp free on each side of the text
            val available = with(rule.density) { node.size.width - 2 * 16.dp.roundToPx() }
            assertTrue("The value needs $needed px, but has $available px", needed <= available)
        }
    }
}
