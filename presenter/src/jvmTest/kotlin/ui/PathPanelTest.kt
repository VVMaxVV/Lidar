package ui

import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import ui.theme.LightColors
import viewModel.PathAlgorithm
import viewModel.SimulatorState

private const val NO_RESULT = "Shown during a drive"
private val RESULT = Regex("\\d+ m · \\d+ cells")

internal class PathPanelTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = TestApp(rule)

    @Before
    fun setUp() {
        rule.setContent { app.window.start() }
        app.waitABit()
        railButton("Path").performClick()
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun railButton(name: String) = rule.onNode(
        hasText(name) and hasRole(Role.Button) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected),
    )

    private fun switch(name: String) = rule.onNode(hasText(name) and isToggleable())

    private fun map() = Pixels(rule.onNodeWithTag("map").captureToImage())

    private fun card() = rule.onNode(hasRole(Role.RadioButton))

    private fun cardTexts() =
        card().fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    @Test
    fun `GIVEN the rail THEN the path is between the driving and the lidar`() {
        val names = listOf("Drive", "Path", "Lidar", "Map")

        assertEquals(names, names.sortedBy { railButton(it).fetchSemanticsNode().positionInRoot.y })
        railButton("Path").assertIsSelected()
    }

    @Test
    fun `GIVEN the panel THEN A star is the only algorithm and it is chosen`() {
        rule.onAllNodes(hasRole(Role.RadioButton)).assertCountEquals(PathAlgorithm.entries.size)
        card().assertIsSelected().assertTextContains("A*").performClick()

        card().assertIsSelected()
        assertEquals(PathAlgorithm.A_STAR, app.state.algorithm)
    }

    @Test
    fun `GIVEN a drive THEN the card tells its result only until it stops`() {
        card().assertTextContains(NO_RESULT)
        app.viewModel.setGoal("0", "15")

        app.viewModel.toggleMoveToGoal()
        app.waitABit()
        app.waitABit()
        assertTrue("${cardTexts()}", cardTexts().any(RESULT::matches))

        app.viewModel.toggleMoveToGoal()
        app.waitABit()
        card().assertTextContains(NO_RESULT)
    }

    @Test
    fun `GIVEN the switches THEN they keep their state while another panel is open`() {
        switch("Planned path").assert(hasRole(Role.Switch)).assertIsOn().performClick()
        switch("Explored cells").assert(hasRole(Role.Switch)).assertIsOff().performClick()
        app.waitABit()

        railButton("Map").performClick()
        railButton("Path").performClick()

        switch("Planned path").assertIsOff()
        switch("Explored cells").assertIsOn()
    }

    @Test
    fun `GIVEN a drive THEN the switches change the map`() {
        val cell = LightColors.muted.copy(alpha = 0.2f).compositeOver(LightColors.surface)
        app.viewModel.setGoal("0", "15")
        app.viewModel.toggleMoveToGoal()
        app.waitABit()
        val before = map()

        switch("Explored cells").performClick()
        switch("Planned path").performClick()
        app.waitABit()

        val after = map()
        assertTrue(app.state.plannedPath.isNotEmpty())
        assertTrue("${before.countNear(cell)}", before.countNear(cell) < 100)
        assertTrue("${after.countNear(cell)}", after.countNear(cell) > 200)
        // The goal itself stays
        val goal = LightColors.goal
        assertTrue(after.count(goal) in 1 until before.count(goal))
        app.viewModel.toggleMoveToGoal()
        app.waitABit()
        assertTrue("${map().countNear(cell)}", map().countNear(cell) < 100)
    }

    @Test
    fun `GIVEN no path or no cells yet THEN there is no result`() {
        val state = SimulatorState(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)), plannedPath = listOf(Point(0, 9)))

        assertEquals("9 m · 12 cells", resultText(state, 12))
        assertNull(resultText(state, 0))
        assertNull(resultText(state.copy(plannedPath = emptyList()), 12))
    }
}
