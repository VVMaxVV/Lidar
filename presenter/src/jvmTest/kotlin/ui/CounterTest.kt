package ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material.TextField
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

internal class CounterTest {
    @get:Rule
    val rule = createComposeRule()

    private var reported: Number? = null

    private val field get() = rule.onAllNodes(hasSetTextAction())[0]

    @Before
    fun setUp() = rule.setContent {
        Column {
            Counter(name = "Value", startValue = 32, minValue = 16, maxValue = 160, step = 16) { reported = it }
            TextField("", {}, Modifier.testTag("other"))
        }
    }

    @Test
    fun `GIVEN minimum 16 WHEN typing 48 digit by digit THEN the text is not replaced`() {
        field.performTextClearance()
        field.performTextInput("4")
        field.assertTextEquals("4")
        assertEquals(16, reported)

        field.performTextInput("8")

        field.assertTextEquals("48")
        assertEquals(48, reported)
    }

    @Test
    fun `GIVEN value above the maximum WHEN focus is lost THEN the limit is shown`() {
        field.performTextClearance()
        field.performTextInput("999")

        rule.onNodeWithTag("other").performClick()

        field.assertTextEquals("160")
        assertEquals(160, reported)
    }

    @Test
    fun `GIVEN text that is not a number WHEN plus is clicked THEN it counts from the last value`() {
        field.performTextClearance()

        rule.onNodeWithContentDescription("Increment Value").performClick()

        field.assertTextEquals("48")
        assertEquals(48, reported)
    }
}
