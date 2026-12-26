package util.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ui.theme.LidarTheme
import viewModel.Message

private const val SHORT = "Enter whole numbers for X and Y"
private val LONG = "Unexpected error: something went wrong. ".repeat(5).trim()

internal class ToastTest {
    @get:Rule
    val rule = createComposeRule()

    private fun show(text: String) = rule.setContent {
        Box(Modifier.width(400.dp)) { Toast(Message(1, text)) }
    }

    private fun assertWholeTextIsVisible(text: String) {
        rule.setContent {
            LidarTheme {
                Column(Modifier.width(400.dp)) {
                    Toast(Message(1, text))
                    // The same text in the same width with nothing limiting its height
                    Box(Modifier.width((400 - 2 * 32).dp)) {
                        Text(text, Modifier.testTag("reference"), style = LidarTheme.medium)
                    }
                }
            }
        }

        // The node of the toast is the room left for its text inside the background
        val toast = rule.onNode(hasText(text) and !hasTestTag("reference")).fetchSemanticsNode().size
        val needed = rule.onNodeWithTag("reference").fetchSemanticsNode().size
        assertEquals(needed.width, toast.width)
        assertTrue("The text needs ${needed.height} px, but has ${toast.height} px", toast.height >= needed.height)
    }

    @Test
    fun `GIVEN a short message THEN its whole height is visible`() = assertWholeTextIsVisible(SHORT)

    @Test
    fun `GIVEN a message that wraps THEN all its lines are visible`() = assertWholeTextIsVisible(LONG)

    @Test
    fun `GIVEN a long message THEN it stays longer than a short one`() {
        rule.mainClock.autoAdvance = false
        show(LONG)

        rule.mainClock.advanceTimeBy(8_000)
        rule.onNodeWithText(LONG).assertExists()

        rule.mainClock.advanceTimeBy(8_000)
        rule.onNodeWithText(LONG).assertDoesNotExist()
    }

    @Test
    fun `GIVEN a short message THEN it goes away after two seconds`() {
        rule.mainClock.autoAdvance = false
        show(SHORT)

        rule.mainClock.advanceTimeBy(1_500)
        rule.onNodeWithText(SHORT).assertExists()

        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText(SHORT).assertDoesNotExist()
    }

    @Test
    fun `GIVEN a huge message THEN its time is limited`() {
        assertEquals(15_000L, toastDurationMs("x".repeat(10_000)))
    }
}
