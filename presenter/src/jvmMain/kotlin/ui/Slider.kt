package ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import ui.theme.LidarTheme
import kotlin.math.abs
import kotlin.math.roundToInt

private val THUMB_RADIUS = 8.dp
private val TRACK_WIDTH = 4.dp

/**
 * A slider of the design. It goes in steps, but shows any [value] of the range where it is.
 * Only the keyboard gives it the focus, so after a drag with the mouse the arrows still turn the robot.
 *
 * @param stateText the value for a screen reader
 * @param onPress when the mouse takes it, before [onChange]
 * @param onStep gets true for a step up and false for a step down
 */
@Composable
internal fun Slider(
    name: String,
    value: Int,
    stateText: String,
    range: IntRange,
    step: Int,
    onPress: () -> Unit,
    onChange: (Int) -> Unit,
    onStep: (isUp: Boolean) -> Unit,
) {
    val colors = LidarTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val shownValue by rememberUpdatedState(value)
    val press by rememberUpdatedState(onPress)
    val change by rememberUpdatedState(onChange)
    fun changeTo(fraction: Float) = change(range.nearestStep(fraction, step))

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(28.dp)
            .focusRing(interactions, LidarTheme.smallShape)
            .onKeyEvent { event -> event.isStepUp()?.also(onStep) != null }
            .focusable(interactionSource = interactions)
            .semantics {
                contentDescription = name
                stateDescription = stateText
                progressBarRangeInfo = ProgressBarRangeInfo(
                    value.toFloat(),
                    range.first.toFloat()..range.last.toFloat(),
                    steps = (range.last - range.first) / step - 1,
                )
                setProgress { target ->
                    if (target.isNaN()) return@setProgress false
                    changeTo((target - range.first) / (range.last - range.first))
                    true
                }
            }
            .pointerInput(range, step) { slide({ range.fractionOf(shownValue) }, { press() }, ::changeTo) },
    ) {
        val start = Offset(THUMB_RADIUS.toPx(), center.y)
        val end = Offset(size.width - THUMB_RADIUS.toPx(), center.y)
        val thumb = start + (end - start) * range.fractionOf(value)
        // The track goes to the very edges, with its round ends
        val overhang = Offset(THUMB_RADIUS.toPx() - TRACK_WIDTH.toPx() / 2, 0f)
        drawLine(colors.line, start - overhang, end + overhang, TRACK_WIDTH.toPx(), StrokeCap.Round)
        drawLine(colors.accent, start - overhang, thumb, TRACK_WIDTH.toPx(), StrokeCap.Round)
        drawCircle(colors.accent, THUMB_RADIUS.toPx(), thumb)
    }
}

/** The thumb jumps to a press beside it, and is moved from where it is by a press on it. */
private suspend fun PointerInputScope.slide(thumb: () -> Float, onPress: () -> Unit, onChange: (Float) -> Unit) =
    awaitEachGesture {
        val radius = THUMB_RADIUS.toPx()
        val length = (size.width - 2 * radius).coerceAtLeast(1f)
        val down = awaitFirstDown()
        down.consume()
        onPress()
        val fromThumb = down.position.x - radius - thumb() * length
        val grip = if (abs(fromThumb) <= radius) fromThumb else 0f
        if (grip != fromThumb) onChange((down.position.x - radius) / length)
        drag(down.id) {
            it.consume()
            onChange((it.position.x - grip - radius) / length)
        }
    }

private fun IntRange.fractionOf(value: Int) = (value - first).toFloat() / (last - first)

private fun IntRange.nearestStep(fraction: Float, step: Int): Int {
    val steps = (last - first) / step
    return first + (fraction.coerceIn(0f, 1f) * steps).roundToInt() * step
}

/** Null if the event is not for the slider. The release of a key is not: the robot may be waiting for it. */
private fun KeyEvent.isStepUp(): Boolean? = when (key.takeIf { type == KeyEventType.KeyDown }) {
    Key.DirectionRight, Key.DirectionUp -> true
    Key.DirectionLeft, Key.DirectionDown -> false
    else -> null
}
