package ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextReplacement
import model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The parts of the real window working together. */
@OptIn(ExperimentalTestApi::class)
internal class MainWindowTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = TestApp(rule)
    private val goalX get() = rule.onNodeWithContentDescription("Goal X")
    private val goalY get() = rule.onNodeWithContentDescription("Goal Y")

    @Before
    fun setUp() {
        rule.setContent { app.window.start() }
        app.waitABit()
    }

    private fun railButton(name: String) =
        rule.onNode(hasText(name) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))

    private fun viewButton(name: String) = rule.onNode(hasText(name) and isToggleable())

    private fun counter(name: String) = rule.onNode(hasContentDescription(name) and hasSetTextAction())

    @Test
    fun `GIVEN a click on the map THEN the goal is at the nearest whole coordinates and the keys work`() {
        goalX.performClick()
        // The middle of the first location is (0, 5)
        rule.onNodeWithTag("map").performMouseInput { click(center + Offset(1f, 1f)) }
        app.waitABit()

        assertEquals(Point(0, 5), app.state.goal)
        goalX.assertTextEquals("0")
        goalY.assertTextEquals("5")
        rule.onNodeWithText("0, 5").assertExists()

        rule.onRoot().performKeyInput { keyDown(Key.W) }
        assertTrue(app.waitABit() > 2)
        rule.onRoot().performKeyInput { keyUp(Key.W) }
    }

    @Test
    fun `GIVEN typed coordinates THEN Enter and the button set the goal`() {
        goalX.performTextReplacement("-3")
        goalY.performTextReplacement("4")
        goalY.performKeyInput {
            keyDown(Key.Enter)
            keyUp(Key.Enter)
        }
        app.waitABit()
        assertEquals(Point(-3, 4), app.state.goal)

        goalX.performTextReplacement("6")
        rule.onNodeWithText("Set goal").performClick()
        app.waitABit()
        assertEquals(Point(6, 4), app.state.goal)
    }

    @Test
    fun `GIVEN another location THEN the fields are empty like the goal, but typed numbers stay`() {
        rule.onNodeWithTag("map").performMouseInput { click(center) }
        app.waitABit()
        goalY.assertTextEquals("5")
        // The panel is closed when the goal is cleared
        railButton("Map").performClick()
        rule.onNodeWithText("Set second sample location").performClick()
        app.waitABit()
        railButton("Drive").performClick()
        listOf(goalX, goalY).forEach { it.assertTextEquals("") }

        rule.onNodeWithTag("map").performMouseInput { click(center) }
        app.waitABit()
        goalX.performTextReplacement("12")
        app.viewModel.setLocation(app.viewModel.locations.first())
        app.waitABit()

        assertEquals(null, app.state.goal)
        goalX.assertTextEquals("12")
    }

    @Test
    fun `GIVEN a click on the sensor THEN it takes the focus from a text field`() {
        goalX.performClick()

        rule.onNodeWithTag("sensor").performClick()

        rule.onRoot().performKeyInput { keyDown(Key.W) }
        assertTrue(app.waitABit() > 2)
        rule.onRoot().performKeyInput { keyUp(Key.W) }
    }

    @Test
    fun `GIVEN wrong coordinates THEN both fields show it until one is changed`() {
        val isWrong = SemanticsMatcher.keyIsDefined(SemanticsProperties.Error)
        rule.onNodeWithText("Set goal").performClick()
        goalX.assert(isWrong)
        goalY.assert(isWrong)
        rule.onNodeWithText("Enter whole numbers for X and Y").assertExists()

        goalX.performTextReplacement("1")

        goalY.assert(!isWrong)
    }

    @Test
    fun `GIVEN another view THEN only its sections are shown`() {
        val sections = mapOf("Both" to listOf("map", "sensor"), "Map" to listOf("map"), "Sensor" to listOf("sensor"))
        viewButton("Both").assertIsOn()
        for ((name, shown) in sections.entries.reversed()) {
            viewButton(name).performClick()

            viewButton(name).assertIsOn()
            (sections.keys - name).forEach { viewButton(it).assertIsOff() }
            listOf("map", "sensor").forEach {
                if (it in shown) rule.onNodeWithTag(it).assertExists() else rule.onNodeWithTag(it).assertDoesNotExist()
            }
        }
    }

    @Test
    fun `GIVEN the menu is hidden and shown THEN the same panel is open`() {
        railButton("Map").performClick()
        rule.onNodeWithText("Hide menu").performClick()
        rule.onNodeWithTag("rail").assertDoesNotExist()
        rule.onNodeWithTag("panel").assertDoesNotExist()

        rule.onNodeWithText("Show menu").performClick()

        railButton("Map").assertIsSelected()
        rule.onNodeWithText("Clear trajectory").assertExists()
    }

    @Test
    fun `GIVEN an open panel THEN its rail button and the chevron close it`() {
        railButton("Drive").assertIsSelected()
        railButton("Drive").assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))
        railButton("Drive").performClick()
        rule.onNodeWithTag("panel").assertDoesNotExist()
        railButton("Drive").assertIsNotSelected()
        railButton("Drive").assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))

        railButton("Lidar").performClick()
        rule.onNodeWithText("Set config").assertExists()
        rule.onNodeWithContentDescription("Hide panel").performClick()

        rule.onNodeWithTag("panel").assertDoesNotExist()
    }

    @Test
    fun `GIVEN values that are not applied yet WHEN their panels are hidden THEN they are kept`() {
        goalX.performTextReplacement("12")
        railButton("Lidar").performClick()
        counter("Number of sectors").performTextReplacement("7")
        counter("Visible ray length").performTextReplacement("33")

        railButton("Map").performClick()
        rule.onNodeWithText("Hide menu").performClick()
        rule.onNodeWithText("Show menu").performClick()
        railButton("Lidar").performClick()

        counter("Number of sectors").assertTextEquals("7")
        counter("Visible ray length").assertTextEquals("33.00")
        assertEquals(16, app.state.view?.sectors)
        rule.onNodeWithText("Set config").performClick()
        app.waitABit()
        assertEquals(7, app.state.view?.sectors)
        assertEquals(33.0, app.state.view?.maxRange)
        railButton("Drive").performClick()
        goalX.assertTextEquals("12")
    }
}
