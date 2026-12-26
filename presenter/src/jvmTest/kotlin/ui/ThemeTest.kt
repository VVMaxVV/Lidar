package ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.rightClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import ui.theme.DarkColors
import ui.theme.LidarColors
import ui.theme.LightColors

private val PARTS = listOf("map", "sensor", "rail", "panel", "header", "footer")

@OptIn(ExperimentalTestApi::class)
internal class ThemeTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = TestApp(rule)
    private val toggle get() = rule.onNodeWithContentDescription("Switch light or dark theme")

    @Before
    fun setUp() {
        rule.setContent { app.window.start() }
        app.waitABit()
    }

    private fun pixelsOf(tag: String): List<Color> {
        val map = rule.onNodeWithTag(tag).captureToImage().toPixelMap()
        return (0 until map.height).flatMap { y -> (0 until map.width).map { x -> map[x, y] } }
    }

    private fun assertPainted(colors: LidarColors, other: LidarColors) {
        PARTS.forEach { tag ->
            val pixels = pixelsOf(tag).toSet()
            val own = buildList {
                add(colors.muted)
                if (tag != "rail") add(colors.ink)
                if (tag == "map" || tag == "sensor") add(colors.accent)
                add(if (tag == "rail") colors.background else colors.surface)
            }
            own.forEach { assertTrue("No $it in $tag", it in pixels) }
            // Without the ink: the light one is almost the surface of the dark theme
            listOf(other.surface, other.background, other.accent, other.line, other.grid).forEach {
                assertTrue("$it of the other theme is in $tag", it !in pixels)
            }
        }
    }

    @Test
    fun `GIVEN the theme button THEN it repaints the whole window both ways`() {
        assertPainted(LightColors, DarkColors)
        val light = PARTS.associateWith(::pixelsOf)

        toggle.performClick()
        assertPainted(DarkColors, LightColors)
        toggle.performClick()

        // The rail is left out: the mouse is over it
        (PARTS - "rail").forEach { assertEquals(it, light[it], pixelsOf(it)) }
    }

    private fun assertMenuPainted(colors: LidarColors) {
        rule.onNodeWithContentDescription("Goal X").performMouseInput { rightClick() }

        // The names of the items depend on the language of the system
        val item = rule.onAllNodes(hasAnyAncestor(isPopup()) and hasClickAction()).onFirst()
        assertEquals(colors.surface, item.captureToImage().toPixelMap()[1, 1])

        rule.onNodeWithTag("sensor").performClick()
        rule.onNode(isPopup()).assertDoesNotExist()
    }

    @Test
    fun `GIVEN any theme THEN the menu of a text field has its colors`() {
        assertMenuPainted(LightColors)

        toggle.performClick()

        assertMenuPainted(DarkColors)
    }

    @Test
    fun `GIVEN a click on the theme button THEN the keys still drive the robot`() {
        toggle.performClick()

        rule.onRoot().performKeyInput { keyDown(Key.W) }

        assertTrue(app.waitABit() > 2)
        rule.onRoot().performKeyInput { keyUp(Key.W) }
    }
}
