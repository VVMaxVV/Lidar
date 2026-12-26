package ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** The least contrast of a normal text that WCAG AA allows. */
private const val MIN_CONTRAST = 4.5f

internal class LidarColorsTest {
    private fun contrast(first: Color, second: Color): Float {
        val (dark, light) = listOf(first.luminance(), second.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test
    fun `GIVEN any palette THEN every text can be read on its background`() {
        for (colors in listOf(LightColors, DarkColors)) {
            with(colors) {
                val texts = mapOf(
                    "text" to (ink to surface),
                    "hint" to (muted to surface),
                    "rail, view button or algorithm that is not ready" to (muted to background),
                    "open panel" to (accent to soft),
                    "hint of the chosen algorithm" to (muted to soft),
                    "Go to goal" to (onAccent to accent),
                    "goal" to (goal to surface),
                    "toast" to (surface to ink),
                )
                texts.forEach { (name, pair) ->
                    val contrast = contrast(pair.first, pair.second)
                    assertTrue("$name, light = $isLight: $contrast", contrast >= MIN_CONTRAST)
                }
            }
        }
    }
}
