package ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import model.Location
import model.Point
import model.Position
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import ui.theme.DarkColors
import ui.theme.LightColors
import util.Viewport
import viewModel.Movement

/** The Map panel in the real window. */
internal class MapPanelTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = TestApp(rule)
    private val locations = app.viewModel.locations

    @Before
    fun setUp() {
        rule.setContent { app.window.start() }
        app.waitABit()
        rule.onNode(hasText("Map") and hasRole(Role.Button) and isRailButton).performClick()
    }

    private val isRailButton = SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun card(location: Location) = rule.onNode(hasText(location.name) and hasRole(Role.RadioButton))

    private val trajectorySwitch get() = rule.onNode(hasText("Show on map") and isToggleable())

    private fun assertOnlySelected(chosen: Location) = locations.forEach {
        if (it == chosen) card(it).assertIsSelected() else card(it).assertIsNotSelected()
    }

    /** The thumbnail is at the top of its card, in the middle. */
    private fun thumbnailOf(location: Location): Rect = with(rule.density) {
        val card = card(location).fetchSemanticsNode().boundsInRoot
        Rect(Offset(card.center.x - 28.dp.toPx(), card.top + 8.dp.toPx()), 56.dp.toPx(), 52.dp.toPx())
    }

    private fun Rect(topLeft: Offset, width: Float, height: Float) =
        Rect(topLeft.x, topLeft.y, topLeft.x + width, topLeft.y + height)

    @Test
    fun `GIVEN the panel THEN every location has a card in its order and the present one is chosen`() {
        assertEquals(4, locations.size)
        val cards = rule.onAllNodes(hasRole(Role.RadioButton)).fetchSemanticsNodes()

        val inReadingOrder = cards.sortedWith(compareBy({ it.positionInRoot.y }, { it.positionInRoot.x }))
            .map { it.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString { text -> text.text } }
        assertEquals(locations.map { it.name }, inReadingOrder)
        assertOnlySelected(locations.first())
    }

    @Test
    fun `GIVEN a drive WHEN another location is clicked THEN the robot is at its start without a goal and a way`() {
        app.viewModel.setGoal("0", "15")
        app.viewModel.toggleMoveToGoal()
        app.waitABit()
        app.waitABit()
        assertTrue(app.state.trajectory.isNotEmpty())

        card(locations[2]).performClick()
        app.refresh()

        assertOnlySelected(locations[2])
        assertEquals(locations[2], app.state.location)
        assertEquals(locations[2].start, app.state.position)
        assertEquals(Movement.STOPPED, app.state.movement)
        assertNull(app.state.goal)
        assertEquals(emptyList<Point>(), app.state.trajectory)
    }

    @Test
    fun `GIVEN the robot has moved WHEN the chosen location is clicked THEN it starts again`() {
        val start: Position = locations.first().start
        app.viewModel.setGoal("0", "15")
        app.viewModel.toggleMoveToGoal()
        app.waitABit()
        assertTrue(app.state.position != start)

        card(locations.first()).performClick()
        app.refresh()

        assertEquals(start, app.state.position)
        assertOnlySelected(locations.first())
    }

    @Test
    fun `GIVEN the keyboard THEN a location can be reached and chosen, and its focus is visible`() {
        card(locations[0]).requestFocus()
        val card = card(locations[1]).fetchSemanticsNode().boundsInRoot
        // Above the card, where only the ring is
        val place = with(rule.density) { Offset(card.center.x, card.top - 3.dp.toPx()) }
        fun ring() = Pixels(rule.onRoot().captureToImage()).column(place.x.toInt())[place.y.toInt()]
        assertEquals(LightColors.surface, ring())

        rule.onRoot().performKeyInput { pressKey(Key.Tab) }
        assertEquals(LightColors.accent, ring())
        rule.onRoot().performKeyInput { pressKey(Key.Enter) }
        app.refresh()

        assertOnlySelected(locations[1])
    }

    @Test
    fun `GIVEN both themes THEN every thumbnail shows the walls of its location`() {
        for (colors in listOf(LightColors, DarkColors)) {
            val pixels = Pixels(rule.onRoot().captureToImage())
            for (location in locations) {
                val box = thumbnailOf(location)
                val margin = with(rule.density) { 2.dp.toPx() }
                val viewport = Viewport.around(boundsOf(location.walls), box.size, margin)
                for (wall in location.walls) {
                    val middle = Point(
                        (wall.startPoint.x + wall.endPoint.x) / 2,
                        (wall.startPoint.y + wall.endPoint.y) / 2,
                    )
                    val place = box.topLeft + viewport.toScreen(middle)
                    // A line between two pixels is smooth
                    val around = (-1..1).flatMap { dy ->
                        pixels.row(place.y.toInt() + dy).slice(place.x.toInt() - 1..place.x.toInt() + 1)
                    }
                    assertTrue("$middle of ${location.name}: ${around.map { it.hex }}", colors.ink in around)
                }
            }
            rule.onNodeWithContentDescription("Switch light or dark theme").performClick()
            app.refresh()
        }
    }

    @Test
    fun `GIVEN the switch and the button THEN they hide and clear the trajectory`() {
        app.viewModel.setGoal("0", "15")
        app.viewModel.toggleMoveToGoal()
        app.waitABit()
        app.waitABit()
        app.viewModel.toggleMoveToGoal()
        app.refresh()

        trajectorySwitch.assert(hasRole(Role.Switch)).assertIsOn().performClick()
        app.refresh()
        trajectorySwitch.assertIsOff()
        assertEquals(false, app.state.isTrajectoryVisible)
        assertTrue(app.state.trajectory.isNotEmpty())

        rule.onNodeWithText("Clear trajectory").performClick()
        app.refresh()
        assertEquals(emptyList<Point>(), app.state.trajectory)
        assertEquals(false, app.state.isTrajectoryVisible)
    }
}
