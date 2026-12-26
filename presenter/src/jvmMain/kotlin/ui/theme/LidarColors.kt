package ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Every color of the window. Another palette is another instance of this class. */
@Immutable
internal data class LidarColors(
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
)

internal val LightColors = LidarColors(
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
)
