package ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.toSize
import model.PathAlgorithm
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import ui.Pixels.Companion.isNear
import ui.theme.DarkColors
import ui.theme.LidarColors
import ui.theme.LightColors
import viewModel.SimulatorState

private const val NO_RESULT = "Shown during a drive"
private val RESULT = Regex("\\d+ m · \\d+ cells")

internal class PathPanelTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = TestApp(rule)

    private lateinit var textMeasurer: TextMeasurer

    @Before
    fun setUp() {
        rule.setContent {
            textMeasurer = rememberTextMeasurer()
            app.window.start()
        }
        app.waitABit()
        railButton("Path").performClick()
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun railButton(name: String) = rule.onNode(
        hasText(name) and hasRole(Role.Button) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected),
    )

    private fun switch(name: String) = rule.onNode(hasText(name) and isToggleable())

    private fun map() = Pixels(rule.onNodeWithTag("map").captureToImage())

    private fun card(title: String = "A*") = rule.onNode(hasText(title) and hasRole(Role.RadioButton))

    private fun cardTexts() =
        card().fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    @Test
    fun `GIVEN the rail THEN the path is between the driving and the lidar`() {
        val names = listOf("Drive", "Path", "Lidar", "Map")

        assertEquals(names, names.sortedBy { railButton(it).fetchSemanticsNode().positionInRoot.y })
        railButton("Path").assertIsSelected()
    }

    @Test
    fun `GIVEN the panel THEN every algorithm has a card and A star is chosen`() {
        rule.onAllNodes(hasRole(Role.RadioButton)).assertCountEquals(PathAlgorithm.entries.size)
        card().assertIsEnabled().assertIsSelected().assertTextContains("A*").performClick()

        card().assertIsSelected()
        assertEquals(PathAlgorithm.A_STAR, app.state.algorithm)
    }

    @Test
    fun `GIVEN an algorithm that is not ready THEN neither the mouse nor the keyboard can choose it`() {
        val notReady = card("D* Lite").assertIsNotEnabled().assertIsNotSelected().assertTextContains("Not ready yet")

        notReady.performClick()
        app.waitABit()
        notReady.assertIsNotSelected()

        // The next stop after A* is behind the card
        card().requestFocus()
        rule.onRoot().performKeyInput { pressKey(Key.Tab) }
        switch("Planned path").assertIsFocused()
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

    /** Drives to a goal behind the robot: its rays do not cover the cells there, and the grid only some of them. */
    private fun startDrive() {
        app.viewModel.setGoal("8", "-7")
        app.viewModel.toggleMoveToGoal()
        app.waitABit()
        assertTrue(app.state.plannedPath.isNotEmpty())
    }

    /** Where the map is empty now in the middle of an explored cell: no letter, wall, ray or line is there. */
    private fun emptyPlacesOfCells(map: Pixels): List<Offset> {
        val size = rule.onNodeWithTag("map").fetchSemanticsNode().size.toSize()
        val viewport = MapScales(app.state.location!!.walls, rule.density) {
            textMeasurer.measure(it)
        }.at(size).viewport
        val places = app.viewModel.exploredCells.value.map(viewport::toScreen)
        return places.filter { map.spotAt(it) == LightColors.surface }.also { assertTrue("$places", it.size >= 3) }
    }

    private fun assertCells(places: List<Offset>, colors: LidarColors) {
        val cell = colors.muted.copy(alpha = 0.2f).compositeOver(colors.surface)
        val map = map()
        places.forEach { assertTrue("${map.spotAt(it)?.hex} at $it", map.spotAt(it)?.isNear(cell) == true) }
    }

    @Test
    fun `GIVEN a drive THEN the explored cells are on the map while they are switched on and the robot drives`() {
        startDrive()
        app.viewModel.showPlannedPath(false)
        app.refresh()
        val places = emptyPlacesOfCells(map())

        switch("Explored cells").performClick()
        app.refresh()
        assertCells(places, LightColors)

        rule.onNodeWithContentDescription("Switch light or dark theme").performClick()
        app.refresh()
        assertCells(places, DarkColors)

        rule.onNodeWithContentDescription("Switch light or dark theme").performClick()
        app.viewModel.toggleMoveToGoal()
        app.refresh()
        val stopped = map()
        places.forEach { assertEquals(LightColors.surface, stopped.spotAt(it)) }
    }

    @Test
    fun `GIVEN a drive THEN the planned path can be switched off, the goal stays`() {
        startDrive()
        val before = map().placesNear(LightColors.goal)

        switch("Planned path").performClick()
        app.refresh()

        // The robot has not moved, so everything else is the same, the letters too
        val after = map().placesNear(LightColors.goal)
        assertTrue(after.isNotEmpty() && before.containsAll(after))
        assertTrue("${before.size} and ${after.size}", before.size > after.size)
    }

    @Test
    fun `GIVEN no path or no cells yet THEN there is no result`() {
        val state = SimulatorState(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)), plannedPath = listOf(Point(0, 9)))

        assertEquals("9 m · 12 cells", resultText(state, 12))
        assertNull(resultText(state, 0))
        assertNull(resultText(state.copy(plannedPath = emptyList()), 12))
    }
}
