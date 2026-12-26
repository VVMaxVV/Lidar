package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ui.theme.LidarTheme

internal val CONTROL_HEIGHT = 44.dp

/** For the buttons without an own background. */
private const val HOVER_SHADE = 0.03f

/** The look that all the buttons share: the shape, the shade under the mouse and the focus ring. */
@Composable
internal fun Modifier.buttonLook(
    interactions: InteractionSource,
    background: Color,
    border: Color? = null,
    shape: RoundedCornerShape = LidarTheme.shape,
): Modifier {
    val isHovered = interactions.collectIsHoveredAsState().value
    val colors = LidarTheme.colors
    val shown = when {
        !isHovered -> background
        background == Color.Transparent -> colors.ink.copy(alpha = HOVER_SHADE)
        else -> background.brighterBy(colors.hoverBrightness)
    }
    return focusRing(interactions, shape)
        .clip(shape)
        .background(shown)
        .then(if (border == null) Modifier else Modifier.border(1.dp, border, shape))
}

private fun Color.brighterBy(factor: Float) = copy(
    red = (red * factor).coerceAtMost(1f),
    green = (green * factor).coerceAtMost(1f),
    blue = (blue * factor).coerceAtMost(1f),
)

/** A button of the design with a text. It grows if the text needs more lines. */
@Composable
internal fun TextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = LidarTheme.colors.surface,
    border: Color = LidarTheme.colors.line,
    color: Color = LidarTheme.colors.ink,
    style: TextStyle = LidarTheme.medium,
) {
    val interactions = remember { MutableInteractionSource() }
    Box(
        modifier
            .buttonLook(interactions, background, border)
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = CONTROL_HEIGHT)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = color, style = style, textAlign = TextAlign.Center)
    }
}
