package ui.theme

import androidx.compose.foundation.DefaultContextMenuRepresentation
import androidx.compose.foundation.LocalContextMenuRepresentation
import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.defaultScrollbarStyle
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.LocalContentAlpha
import androidx.compose.material.LocalContentColor
import androidx.compose.material.LocalTextStyle
import androidx.compose.material.MaterialTheme
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val LocalLidarColors = staticCompositionLocalOf { LightColors }

/** The look of the window: colors, text styles and shapes. */
internal object LidarTheme {
    val colors: LidarColors
        @Composable get() = LocalLidarColors.current

    val shape = RoundedCornerShape(10.dp)
    val smallShape = RoundedCornerShape(8.dp)

    /** Digits have the same width, so changing numbers do not shake. */
    val body = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        fontFeatureSettings = "tnum",
    )
    val medium = body.copy(fontWeight = FontWeight.Medium)
    val strong = body.copy(fontWeight = FontWeight.SemiBold)
    val title = strong.copy(fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.01).em)
    val hint = body.copy(fontSize = 13.sp)
    val hintMedium = hint.copy(fontWeight = FontWeight.Medium)
    val small = body.copy(fontSize = 12.sp, lineHeight = 16.sp)
    val smallMedium = small.copy(fontWeight = FontWeight.Medium)
}

@Composable
internal fun LidarTheme(colors: LidarColors = LightColors, content: @Composable () -> Unit) {
    // The Material controls that are left get the same colors
    val base = if (colors.isLight) lightColors() else darkColors()
    val materialColors = base.copy(
        primary = colors.accent,
        onPrimary = colors.onAccent,
        background = colors.surface,
        onBackground = colors.ink,
        surface = colors.surface,
        onSurface = colors.ink,
        error = colors.goal,
    )
    MaterialTheme(colors = materialColors) {
        CompositionLocalProvider(
            LocalLidarColors provides colors,
            LocalContentColor provides colors.ink,
            // Material makes texts and icons a bit transparent
            LocalContentAlpha provides 1f,
            LocalScrollbarStyle provides defaultScrollbarStyle().copy(
                unhoverColor = colors.muted.copy(alpha = 0.4f),
                hoverColor = colors.muted.copy(alpha = 0.8f),
            ),
            LocalContextMenuRepresentation provides remember(colors) {
                DefaultContextMenuRepresentation(
                    backgroundColor = colors.surface,
                    textColor = colors.ink,
                    itemHoverColor = colors.soft,
                    disabledTextColor = colors.muted,
                )
            },
            LocalTextStyle provides LidarTheme.body,
            content = content,
        )
    }
}
