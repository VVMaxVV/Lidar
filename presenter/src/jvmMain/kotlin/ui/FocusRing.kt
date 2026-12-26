package ui

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.theme.LidarTheme

private val RING_WIDTH = 2.dp

/** Whether the focus is moved with the keyboard. After a click nobody needs to see where it is. */
internal val LocalKeyboardFocus = staticCompositionLocalOf<MutableState<Boolean>> { mutableStateOf(false) }

/** Goes to the whole window: [isKeyboard] follows what the user works with. */
internal fun Modifier.trackKeyboardFocus(isKeyboard: MutableState<Boolean>) = onPreviewKeyEvent {
    if (it.key == Key.Tab) isKeyboard.value = true
    false
}.pointerInput(isKeyboard) {
    awaitPointerEventScope {
        while (true) {
            if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) isKeyboard.value = false
        }
    }
}

/** A ring around the control that got the focus from the keyboard. It must be in front of any clipping. */
@Composable
internal fun Modifier.focusRing(
    interactions: InteractionSource,
    shape: RoundedCornerShape = LidarTheme.shape,
    offset: Dp = 2.dp,
): Modifier {
    val isFocused = interactions.collectIsFocusedAsState().value
    return focusRing(isFocused && LocalKeyboardFocus.current.value, shape, offset)
}

/** @param offset from the edge of the control to the ring, a negative one puts it inside */
@Composable
internal fun Modifier.focusRing(
    isVisible: Boolean,
    shape: RoundedCornerShape = LidarTheme.shape,
    offset: Dp = 2.dp,
): Modifier {
    if (!isVisible) return this
    val color = LidarTheme.colors.accent
    return drawWithContent {
        drawContent()
        val outset = (offset + RING_WIDTH / 2).toPx()
        val radius = (shape.topStart.toPx(size, this) + outset).coerceAtLeast(0f)
        drawRoundRect(
            color = color,
            topLeft = Offset(-outset, -outset),
            size = Size(size.width + 2 * outset, size.height + 2 * outset),
            cornerRadius = CornerRadius(radius),
            style = Stroke(RING_WIDTH.toPx()),
        )
    }
}
