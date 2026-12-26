package ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import viewModel.Movement

/** Keys pressed in the real window. The simulation runs in virtual time. */
@OptIn(ExperimentalTestApi::class)
internal class DrivingKeysTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = TestApp(rule)
    private val viewModel = app.viewModel

    private var isWindowActive by mutableStateOf(true)

    @Before
    fun setUp() {
        val window = object : WindowInfo {
            override val isWindowFocused get() = isWindowActive
        }
        rule.setContent {
            CompositionLocalProvider(LocalWindowInfo provides window) { app.window.start() }
        }
        waitABit()
    }

    private fun waitABit() = app.waitABit()

    private fun down(key: Key) = rule.onRoot().performKeyInput { keyDown(key) }

    private fun up(key: Key) = rule.onRoot().performKeyInput { keyUp(key) }

    @Test
    fun `GIVEN held key THEN the robot drives until the key is up`() {
        down(Key.W)
        assertTrue(waitABit() > 2)

        up(Key.W)
        waitABit()

        assertEquals(0.0, waitABit(), 0.0)
    }

    @Test
    fun `GIVEN held key WHEN a text field gets the focus THEN the robot stops and typing does not move it`() {
        down(Key.W)
        waitABit()

        rule.onAllNodes(hasSetTextAction())[0].performClick()
        assertEquals(0.0, waitABit(), 0.0)
        up(Key.W)

        rule.onAllNodes(hasSetTextAction())[0].performKeyInput { keyDown(Key.S) }
        assertEquals(0.0, waitABit(), 0.0)

        // From one text field to the other
        rule.onAllNodes(hasSetTextAction())[1].performClick()
        rule.onAllNodes(hasSetTextAction())[1].performKeyInput { keyDown(Key.W) }
        assertEquals(0.0, waitABit(), 0.0)
        rule.onAllNodes(hasSetTextAction())[1].performKeyInput { keyUp(Key.W) }

        rule.onNodeWithTag("map").performClick()
        down(Key.W)
        assertTrue(waitABit() > 2)
        up(Key.W)
    }

    @Test
    fun `GIVEN buttons of the parameters clicked THEN the keys still drive the robot`() {
        rule.onNodeWithText("Lidar").performClick()
        for (button in listOf(
            rule.onNodeWithText("Set config"),
            rule.onNodeWithContentDescription("Increment Number of sectors"),
        )) {
            button.performClick()
            waitABit()

            down(Key.S)
            assertTrue(waitABit() < -2)
            up(Key.S)
            waitABit()
        }
    }

    @Test
    fun `GIVEN a focused text field WHEN it is hidden THEN the keys drive the robot`() {
        val hidings = listOf(
            { rule.onNodeWithContentDescription("Hide panel").performClick() },
            { rule.onNodeWithText("Lidar").performClick() },
            { rule.onNodeWithText("Hide menu").performClick() },
            // A screen reader does not move the focus first
            { rule.onNodeWithText("Hide menu").performSemanticsAction(SemanticsActions.OnClick) },
        )
        hidings.forEach { hide ->
            // Away from the wall behind the robot
            viewModel.setLocation(viewModel.locations.first())
            rule.onAllNodes(hasText("Show menu")).fetchSemanticsNodes().forEach { _ ->
                rule.onNodeWithText("Show menu").performClick()
            }
            if (rule.onAllNodes(hasText("Manual control")).fetchSemanticsNodes().isEmpty()) {
                rule.onNodeWithText("Drive").performClick()
            }
            rule.onNodeWithContentDescription("Goal X").performClick()
            down(Key.S)
            assertEquals(0.0, waitABit(), 0.0)
            up(Key.S)

            hide()

            down(Key.S)
            assertTrue(waitABit() < -2)
            up(Key.S)
            waitABit()
        }
    }

    @Test
    fun `GIVEN the map has the focus WHEN it is hidden THEN the keys drive the robot`() {
        rule.onNodeWithTag("map").performClick()
        rule.onNodeWithText("Sensor").performClick()

        down(Key.W)

        assertTrue(waitABit() > 2)
        up(Key.W)
    }

    @Test
    fun `GIVEN held key WHEN another window becomes active THEN the robot stops`() {
        down(Key.W)
        waitABit()

        isWindowActive = false
        rule.waitForIdle()

        assertEquals(0.0, waitABit(), 0.0)
        isWindowActive = true
        assertEquals(0.0, waitABit(), 0.0)
        // The key works again when it is pressed again
        up(Key.W)
        down(Key.W)
        assertTrue(waitABit() > 2)
        up(Key.W)
    }

    @Test
    fun `GIVEN autopilot started with its button WHEN a key is pressed THEN the robot obeys the key`() {
        viewModel.setGoal("0", "15")
        rule.onNodeWithText("Go to goal").performClick()
        assertTrue(waitABit() > 1)
        rule.onNodeWithText("Stop").assertExists()

        down(Key.S)
        assertTrue(waitABit() < -2)

        assertEquals(Movement.STOPPED, viewModel.state.value.movement)
        rule.onNodeWithText("Go to goal").assertExists()
        up(Key.S)
    }
}
