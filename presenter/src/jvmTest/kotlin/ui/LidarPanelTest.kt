package ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import ui.theme.LightColors
import viewModel.LidarSettings
import viewModel.Movement

/** The Lidar panel in the real window. */
@OptIn(ExperimentalTestApi::class)
internal class LidarPanelTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = TestApp(rule)
    private val lidar get() = app.viewModel.lidar.value
    private val angle get() = app.state.position!!.currentTiltAngle

    @Before
    fun setUp() {
        rule.setContent { app.window.start() }
        app.waitABit()
        openPanel("Lidar")
    }

    private fun openPanel(name: String) =
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected) and hasTextOf(name)).performClick()

    private fun hasTextOf(name: String) = SemanticsMatcher("has the text $name") { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == name } == true
    }

    private fun field(name: String) = rule.onNode(hasContentDescription(name) and hasSetTextAction())

    private fun slider(name: String) =
        rule.onNode(hasContentDescription(name) and SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))

    private fun SemanticsNodeInteraction.focus() = performSemanticsAction(SemanticsActions.RequestFocus)

    /** Where the centre of the thumb is at this part of the way. */
    private fun SemanticsNodeInteraction.placeOf(fraction: Float): Offset {
        val size = fetchSemanticsNode().size
        val radius = with(rule.density) { 8.dp.toPx() }
        return Offset(radius + (size.width - 2 * radius) * fraction, size.height / 2f)
    }

    @Test
    fun `GIVEN a screen reader THEN every field and slider has its name, and the slider its range and value`() {
        val expected = mapOf(
            "Sectors" to Triple("16", "16", ProgressBarRangeInfo(16f, 1f..32f, 30)),
            "Field of view" to Triple("48", "48°", ProgressBarRangeInfo(48f, 16f..160f, 8)),
            "Visible range" to Triple("45", "45 m", ProgressBarRangeInfo(45f, 1f..150f, 148)),
            "Measured range" to Triple("50", "50 m", ProgressBarRangeInfo(50f, 1f..150f, 148)),
        )
        expected.forEach { (name, values) ->
            field(name).assertTextEquals(values.first)
            slider(name).assert(hasStateDescription(values.second)).assertRangeInfoEquals(values.third)
        }

        slider("Field of view").performSemanticsAction(SemanticsActions.SetProgress) { it(70f) }

        assertEquals(64, lidar.fov)
    }

    @Test
    fun `GIVEN minimum 16 WHEN typing 48 digit by digit THEN the text is not replaced`() {
        app.viewModel.changeLidar { it.copy(fov = 32) }
        rule.waitForIdle()
        field("Field of view").performTextClearance()
        field("Field of view").performTextInput("4")
        field("Field of view").assertTextEquals("4")
        assertEquals(32, lidar.fov)

        field("Field of view").performTextInput("8")

        field("Field of view").assertTextEquals("48")
        app.waitABit()
        assertEquals(48.0, app.state.view!!.horizontalFov, 0.0)
    }

    @Test
    fun `GIVEN a number above the maximum WHEN typing it digit by digit THEN the maximum is applied`() {
        val cases = listOf(
            Triple("Measured range", "200", 150),
            Triple("Visible range", "99999999999", 150),
            Triple("Field of view", "161", 160),
            Triple("Field of view", "360", 160),
            Triple("Sectors", "33", 32),
        )
        for ((name, text, highest) in cases) {
            field(name).performTextClearance()
            text.forEach { field(name).performTextInput("$it") }

            field(name).assertTextEquals(text)
            val range = slider(name).fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
            assertEquals(name, highest.toFloat(), range.current)

            rule.onNodeWithTag("map").performClick()

            field(name).assertTextEquals("$highest")
        }
        app.waitABit()
        assertEquals(LidarSettings(sectors = 32, fov = 160, visible = 150, measured = 150), lidar)
        assertEquals(160.0, app.state.view!!.horizontalFov, 0.0)
    }

    @Test
    fun `GIVEN text that is not a possible value WHEN the focus is lost THEN the last one is shown`() {
        for (text in listOf("", "0", "15", "4.5", "-20", "+20", "abc")) {
            field("Field of view").performTextReplacement(text)
            field("Field of view").assertTextEquals(text)

            rule.onNodeWithTag("map").performClick()

            field("Field of view").assertTextEquals("48")
            assertEquals(LidarSettings(), lidar)
        }
    }

    @Test
    fun `GIVEN a typed value between two steps THEN the slider shows it and goes on from it`() {
        field("Field of view").performTextReplacement("50")

        val slider = slider("Field of view")
        slider.assertRangeInfoEquals(ProgressBarRangeInfo(50f, 16f..160f, 8))
        // Only holding the thumb changes nothing
        slider.performMouseInput {
            moveTo(slider.placeOf((50 - 16) / 144f) + Offset(3f, 0f))
            press()
            release()
        }
        assertEquals(50, lidar.fov)

        slider.focus()
        slider.performKeyInput { pressKey(Key.DirectionLeft) }
        assertEquals(48, lidar.fov)
    }

    @Test
    fun `GIVEN a slider focused with the keyboard THEN the arrows change it and do not turn the robot`() {
        val slider = slider("Sectors")
        slider.focus()
        val before = angle

        // Three of them come before the next frame
        slider.performKeyInput { repeat(3) { pressKey(Key.DirectionRight) } }
        slider.performKeyInput { keyDown(Key.DirectionLeft) }
        app.waitABit()
        slider.performKeyInput { keyUp(Key.DirectionLeft) }

        assertEquals(18, lidar.sectors)
        assertEquals(before, angle)
        slider.performKeyInput { keyDown(Key.W) }
        assertTrue(app.waitABit() > 2)
        slider.performKeyInput { keyUp(Key.W) }
        app.waitABit()

        rule.onNodeWithTag("map").performClick()
        assertArrowTurnsTheRobot()
        assertEquals(18, lidar.sectors)
    }

    @Test
    fun `GIVEN an arrow held WHEN a slider gets the focus THEN its release still stops the robot`() {
        rule.onRoot().performKeyInput { keyDown(Key.DirectionRight) }
        app.waitABit()
        slider("Sectors").focus()
        rule.onRoot().performKeyInput { keyUp(Key.DirectionRight) }
        app.waitABit()
        val before = angle

        app.waitABit()

        assertEquals(before, angle)
    }

    @Test
    fun `GIVEN a slider dragged with the mouse THEN every step is applied and the keys drive the robot`() {
        field("Field of view").performTextReplacement("1")
        val slider = slider("Field of view")
        slider.performMouseInput {
            moveTo(slider.placeOf(1f))
            press()
        }
        app.waitABit()
        assertEquals(160.0, app.state.view!!.horizontalFov, 0.0)
        field("Field of view").assertTextEquals("160")

        slider.performMouseInput { moveTo(slider.placeOf(4 / 9f)) }
        app.waitABit()
        assertEquals(80.0, app.state.view!!.horizontalFov, 0.0)
        // Out of the slider
        slider.performMouseInput {
            moveTo(slider.placeOf(-1f) + Offset(0f, 200f))
            release()
        }
        app.waitABit()

        assertEquals(16.0, app.state.view!!.horizontalFov, 0.0)
        slider.assertIsNotFocused()
        assertArrowTurnsTheRobot()
        assertEquals(16, lidar.fov)
    }

    @Test
    fun `GIVEN the secondary button of the mouse THEN a slider does not move`() {
        slider("Sectors").performMouseInput {
            moveTo(Offset(0f, height / 2f))
            press(MouseButton.Secondary)
            release(MouseButton.Secondary)
        }

        assertEquals(LidarSettings(), lidar)
    }

    @Test
    fun `GIVEN the autopilot or a held key WHEN a slider is dragged THEN the robot drives on`() {
        val slider = slider("Measured range")
        fun assertDrives() {
            slider.performMouseInput {
                moveTo(slider.placeOf(0f))
                press()
            }
            repeat(4) { step ->
                slider.performMouseInput { repeat(20) { moveTo(slider.placeOf((step * 20 + it) / 80f)) } }
                assertTrue("step $step", app.waitABit() > 1)
            }
            slider.performMouseInput { release() }
        }

        rule.onRoot().performKeyInput { keyDown(Key.W) }
        assertDrives()
        rule.onRoot().performKeyInput { keyUp(Key.W) }

        app.viewModel.setLocation(app.viewModel.locations.first())
        app.viewModel.setGoal("0", "15")
        app.viewModel.toggleMoveToGoal()
        app.waitABit()
        assertDrives()
        assertEquals(Movement.MOVING, app.state.movement)
    }

    @Test
    fun `GIVEN changed values THEN they survive the change of the panel and the button resets them`() {
        field("Sectors").performTextReplacement("7")
        field("Visible range").performTextReplacement("33")
        openPanel("Map")
        openPanel("Lidar")

        field("Sectors").assertTextEquals("7")
        field("Visible range").assertTextEquals("33")
        app.waitABit()
        assertEquals(7, app.state.view?.sectors)
        assertEquals(33.0, app.state.view?.maxRange)

        field("Measured range").performTextReplacement("")
        // A screen reader does not move the focus
        rule.onNodeWithText("Reset to defaults").performSemanticsAction(SemanticsActions.OnClick)

        listOf("Sectors" to "16", "Field of view" to "48", "Visible range" to "45", "Measured range" to "50")
            .forEach { (name, value) -> field(name).assertTextEquals(value) }
        assertEquals(LidarSettings(), lidar)
    }

    @Test
    fun `THEN the longest value of a field is fully visible`() {
        field("Visible range").performTextReplacement("150")

        val node = field("Visible range").fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        val needed = results.single().let { it.getLineRight(0) - it.getLineLeft(0) }
        val available = node.size.width - with(rule.density) { 16.dp.toPx() }
        assertTrue("The value needs $needed px, but has $available px", needed <= available)
    }

    @Test
    fun `THEN Tab goes to a slider and its focus is visible`() {
        field("Sectors").performClick()
        // Beside the slider, where only the ring is
        val bounds = slider("Sectors").fetchSemanticsNode().boundsInRoot
        fun colorOfRing() = rule.onRoot().captureToImage().toPixelMap().let {
            it[bounds.center.x.toInt(), (bounds.bottom + with(rule.density) { 3.dp.toPx() }).toInt()]
        }
        assertNotEquals(LightColors.accent, colorOfRing())

        rule.onRoot().performKeyInput { pressKey(Key.Tab) }

        slider("Sectors").assertIsFocused()
        assertEquals(LightColors.accent, colorOfRing())
    }

    private fun assertArrowTurnsTheRobot() {
        val before = angle
        rule.onRoot().performKeyInput { keyDown(Key.DirectionRight) }
        app.waitABit()
        rule.onRoot().performKeyInput { keyUp(Key.DirectionRight) }
        assertNotEquals(before, angle)
        app.waitABit()
    }
}
