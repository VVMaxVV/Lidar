package ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Every color of the window. Another palette is another instance of this class. */
@Immutable
internal data class LidarColors(
    val isLight: Boolean,
    /** Behind the rail, the view buttons and the unseen part of the sensor. */
    val background: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val grid: Color,
    val accent: Color,
    /** Text on [accent]. */
    val onAccent: Color,
    /** Behind the selected item. */
    val soft: Color,
    /** The goal, the way to it and wrong input. */
    val goal: Color,
    /** What the background of a button is multiplied by under the mouse. */
    val hoverBrightness: Float,
)

internal val LightColors = LidarColors(
    isLight = true,
    background = Color(0xFFF5F6F7),
    surface = Color(0xFFFFFFFF),
    ink = Color(0xFF171B21),
    muted = Color(0xFF5A626E),
    line = Color(0xFFE2E5E9),
    grid = Color(0xFFEEF0F2),
    accent = Color(0xFF2B54D4),
    onAccent = Color(0xFFFFFFFF),
    soft = Color(0xFFE9EEFC),
    goal = Color(0xFFBF4D0C),
    hoverBrightness = 0.97f,
)

internal val DarkColors = LidarColors(
    isLight = false,
    background = Color(0xFF121519),
    surface = Color(0xFF181C21),
    ink = Color(0xFFE8EBEF),
    muted = Color(0xFF9BA4B0),
    line = Color(0xFF2A3037),
    grid = Color(0xFF20252B),
    accent = Color(0xFF86A6FF),
    onAccent = Color(0xFF10141B),
    soft = Color(0xFF232C42),
    goal = Color(0xFFFF9C61),
    hoverBrightness = 1.15f,
)
