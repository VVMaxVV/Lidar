package ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.requestFocus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The buttons of the manual control in the real window. */
@OptIn(ExperimentalTestApi::class)
internal class DrivePadTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = TestApp(rule)
    private val forward get() = rule.onNodeWithContentDescription("Move forward")

    @Before
    fun setUp() {
        rule.setContent { app.window.start() }
        app.waitABit()
    }

    @Test
    fun `GIVEN a held button THEN the robot drives until it is released`() {
        forward.performMouseInput {
            moveTo(center)
            press()
        }
        assertTrue(app.waitABit() > 2)

        forward.performMouseInput { release() }
        app.waitABit()

        assertEquals(0.0, app.waitABit(), 0.0)
    }

    @Test
    fun `GIVEN a button and its key held together WHEN one is released THEN the robot drives on`() {
        rule.onRoot().performKeyInput { keyDown(Key.W) }
        forward.performClick()
        app.waitABit()
        assertTrue(app.waitABit() > 2)
        rule.onRoot().performKeyInput { keyUp(Key.W) }
        app.waitABit()
        app.viewModel.setLocation(app.viewModel.locations.first())

        forward.performMouseInput {
            moveTo(center)
            press()
        }
        rule.onRoot().performKeyInput {
            keyDown(Key.W)
            keyUp(Key.W)
        }
        app.waitABit()
        assertTrue(app.waitABit() > 2)

        forward.performMouseInput { release() }
        app.waitABit()
        assertEquals(0.0, app.waitABit(), 0.0)
    }

    @Test
    fun `GIVEN a held button WHEN the mouse leaves it THEN the robot stops`() {
        forward.performMouseInput {
            moveTo(center)
            press()
        }
        app.waitABit()

        forward.performMouseInput { moveTo(topLeft - center) }
        app.waitABit()

        assertEquals(0.0, app.waitABit(), 0.0)
    }

    @Test
    fun `GIVEN a held button WHEN its panel is hidden THEN the robot stops`() {
        forward.performMouseInput {
            moveTo(center)
            press()
        }
        app.waitABit()

        // The focus is elsewhere, so the hidden button does not take it away from the keys, which would stop the robot
        rule.onNodeWithTag("map").onParent().requestFocus()
        rule.onNodeWithText("Hide menu").performSemanticsAction(SemanticsActions.OnClick)
        app.waitABit()

        assertEquals(0.0, app.waitABit(), 0.0)
    }

    @Test
    fun `GIVEN a click, a screen reader or the keyboard THEN the robot moves a little`() {
        val activations = listOf(
            { forward.performClick() },
            { forward.performSemanticsAction(SemanticsActions.OnClick) },
            {
                forward.requestFocus()
                forward.performKeyInput {
                    keyDown(Key.Enter)
                    keyUp(Key.Enter)
                }
            },
        )
        activations.forEach { activate ->
            activate()

            val distance = app.waitABit()
            assertTrue("$distance", distance in 0.3..1.0)
            assertEquals(0.0, app.waitABit(), 0.0)
        }
    }

    @Test
    fun `GIVEN a text field with the focus WHEN a button is clicked THEN the keys work again`() {
        rule.onNodeWithContentDescription("Goal X").performClick()
        forward.performClick()
        app.waitABit()

        rule.onRoot().performKeyInput { keyDown(Key.W) }

        assertTrue(app.waitABit() > 2)
        rule.onRoot().performKeyInput { keyUp(Key.W) }
    }

    @Test
    fun `GIVEN a screen reader THEN every button has a name`() =
        listOf("Turn left", "Move forward", "Turn right", "Move left", "Move back", "Move right").forEach {
            rule.onNodeWithContentDescription(it)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        }
}
