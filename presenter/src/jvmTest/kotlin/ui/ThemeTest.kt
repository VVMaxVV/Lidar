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
import org.junit.Assert.assertFalse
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

    private fun pixelsOf(tag: String) = Pixels(rule.onNodeWithTag(tag).captureToImage())

    private fun assertPainted(colors: LidarColors, other: LidarColors) {
        val parts = PARTS.associateWith(::pixelsOf)
        parts.forEach { (tag, pixels) ->
            assertHasOwnColors(tag, pixels, colors)
            assertHasNoColorsOf(other, tag, pixels)
        }
        assertGridPainted(parts.getValue("map"), colors)
        // The lines between the parts, no letter gets there
        val borders = mapOf(
            "rail" to parts.getValue("rail").run { column(row(0).lastIndex) },
            "panel" to parts.getValue("panel").run { column(row(0).lastIndex) },
            "header" to parts.getValue("header").run { row(column(0).lastIndex) },
            "sensor" to parts.getValue("sensor").column(0),
            "footer" to parts.getValue("footer").row(0),
        )
        borders.forEach { (tag, line) ->
            assertEquals("The border of $tag", listOf(colors.line.hex), line.map { it.hex }.distinct())
        }
    }

    private fun assertHasOwnColors(tag: String, pixels: Pixels, colors: LidarColors) {
        val texts = if (tag == "rail") listOf(colors.muted) else listOf(colors.muted, colors.ink)
        texts.forEach { assertTrue("No text ${it.hex} in $tag", pixels.hasText(it)) }
        val spots = buildList {
            add(if (tag == "rail") colors.background else colors.surface)
            if (tag == "map" || tag == "sensor") add(colors.accent)
            if (tag == "sensor") add(colors.background)
        }
        spots.forEach { assertTrue("No spot of ${it.hex} in $tag", pixels.hasSpot(it)) }
        if (tag == "map") assertTrue("No walls of ${colors.ink.hex} in $tag", pixels.hasLine(colors.ink))
    }

    private fun assertHasNoColorsOf(other: LidarColors, tag: String, pixels: Pixels) {
        listOf(other.surface, other.background, other.ink, other.accent, other.line, other.grid).forEach {
            // The edges of the walls are smooth too, the thin lines of the map are checked apart
            val isPainted = pixels.hasSpot(it) || tag != "map" && pixels.hasLine(it)
            assertFalse("${it.hex} of the other theme is in $tag, ${pixels.count(it)} pixels", isPainted)
        }
    }

    /** Only the lines of the grid cross the top of the map. They are between the pixels, so they are paler. */
    private fun assertGridPainted(map: Pixels, colors: LidarColors) {
        val shown = map.row(1).distinct() - colors.surface
        assertTrue("No grid in map", shown.isNotEmpty())
        shown.forEach {
            val isBetween = listOf(Color::red, Color::green, Color::blue).all { channel ->
                val ends = listOf(channel(colors.surface), channel(colors.grid)).sorted()
                channel(it) in ends[0]..ends[1]
            }
            val count = map.row(1).count { pixel -> pixel == it }
            assertTrue("${it.hex} is not of the grid ${colors.grid.hex} in map, $count pixels", isBetween)
        }
    }

    @Test
    fun `GIVEN the theme button THEN it repaints the whole window both ways`() {
        assertPainted(LightColors, DarkColors)
        val light = PARTS.associateWith { pixelsOf(it).all }

        toggle.performClick()
        assertPainted(DarkColors, LightColors)
        toggle.performClick()

        // The rail is left out: the mouse is over it
        (PARTS - "rail").forEach { assertTrue("$it is not as before", light[it] == pixelsOf(it).all) }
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
