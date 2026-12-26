package ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

internal class SmallWindowTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = TestApp(rule)

    /** The rail buttons and the last thing in their panels. */
    private val panels = mapOf(
        "Drive" to "The same keys work unless you are typing in a field.",
        "Lidar" to "Reset to defaults",
        "Map" to "Clear trajectory",
        "Path" to "Explored cells",
    )

    // What is inside the frame of the window on 1366x768 at 150%
    private var height by mutableStateOf(425.dp)

    @Before
    fun setUp() {
        rule.setContent {
            Box(Modifier.requiredSize(895.dp, height)) { app.window.start() }
        }
        app.waitABit()
    }

    private fun open(panel: String) {
        val button = rule.onNode(hasText(panel) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))
        if (button.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected) != true) button.performClick()
    }

    @Test
    fun `the end of every panel can be scrolled to on a very small screen`() = panels.forEach { (panel, last) ->
        open(panel)

        listOf(200.dp, 425.dp).forEach {
            height = it
            rule.onNodeWithText(last, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `the theme button is there without scrolling when the rail does not fit`() {
        height = 200.dp
        rule.waitForIdle()
        val button = rule.onNodeWithContentDescription("Switch light or dark theme").assertIsDisplayed()

        val bottom = button.fetchSemanticsNode().let { it.positionInRoot.y + it.size.height }
        val window = rule.onNodeWithTag("rail").fetchSemanticsNode().let { it.positionInRoot.y + it.size.height }
        assertTrue("$bottom of $window", bottom <= window)
    }

    @Test
    fun `no text is cut off and words are not broken on a very small screen`() {
        app.viewModel.setLocation(app.viewModel.locations.last())
        app.viewModel.setGoal("-1000", "-1000")
        app.waitABit()
        panels.keys.forEach { panel ->
            open(panel)

            val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), true)
                .fetchSemanticsNodes()
            assertTrue("${texts.size}", texts.size > 15)
            texts.forEach { node ->
                val results = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                val layout = results.single()
                val text = layout.layoutInput.text.text
                // The size is in whole pixels, the text can be a part of a pixel bigger
                val width = (0 until layout.lineCount).maxOf { layout.getLineRight(it) - layout.getLineLeft(it) }
                val height = layout.getLineBottom(layout.lineCount - 1)
                val isWhole = width <= layout.size.width + 1 && height <= layout.size.height + 1
                assertTrue("'$text' of $width x $height is cut off to ${layout.size}", isWhole)
                val lines = (0 until layout.lineCount).map {
                    text.substring(layout.getLineStart(it), layout.getLineEnd(it))
                }
                assertTrue("'$text' is shown as $lines", lines.flatMap { it.trim().split(' ') } == text.split(' '))
            }
        }
    }
}
