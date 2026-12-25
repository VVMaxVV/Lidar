package ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import util.Viewport
import util.consts.DefaultValues
import util.getX
import viewModel.SimulatorState
import kotlin.math.roundToInt

private val PLOT_WIDTH = 600.dp
private val PLOT_HEIGHT = 400.dp
private val LEFT_AXIS = 64.dp
private val BOTTOM_AXIS = 40.dp
private val PADDING = 16.dp
private val TICK = 8.dp
private val labelStyle = TextStyle(fontSize = 16.sp)

/** What the sensor sees: it sits at the bottom centre and looks up. */
@Composable
internal fun LidarCanvas(state: SimulatorState, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    Canvas(modifier.size(LEFT_AXIS + PLOT_WIDTH + PADDING, PADDING + PLOT_HEIGHT + BOTTOM_AXIS)) {
        val plot = Size(PLOT_WIDTH.toPx(), PLOT_HEIGHT.toPx())
        translate(LEFT_AXIS.toPx(), PADDING.toPx()) {
            drawRect(Color.Black, size = plot)

            val depth = state.visibleRange ?: return@translate
            val fov = state.config?.horizontalFov ?: return@translate
            if (depth <= 0f) return@translate
            val halfWidth = getX(depth.toDouble(), 90 - fov / 2).toFloat()

            drawAxes(textMeasurer, plot, halfWidth, depth)
            clipRect(0f, 0f, plot.width, plot.height) {
                drawScan(state, Viewport.sensor(plot, halfWidth, depth))
            }
        }
    }
}

private fun DrawScope.drawScan(state: SimulatorState, viewport: Viewport) {
    state.sensorRays.forEach {
        drawLine(DefaultValues.raysColor, viewport.toScreen(it.start), viewport.toScreen(it.end))
    }
    state.detections.forEach { (from, to) ->
        drawLine(
            color = DefaultValues.collisionPointsColor,
            start = viewport.toScreen(from),
            end = viewport.toScreen(to),
            strokeWidth = DefaultValues.COLLISION_LINE_WIDTH.dp.toPx(),
        )
    }
}

private fun DrawScope.drawAxes(textMeasurer: TextMeasurer, plot: Size, halfWidth: Float, depth: Float) {
    val tick = TICK.toPx()
    val verticalSteps = DefaultValues.NUM_VERTICAL_SCALE_LINES - 1
    for (i in 0..verticalSteps) {
        val y = plot.height - plot.height * i / verticalSteps
        drawLine(Color.Black, Offset(-tick * 2, y), Offset(-tick, y))
        val label = textMeasurer.measure("${(depth * i / verticalSteps).roundToInt()}m", labelStyle)
        drawText(label, topLeft = Offset(-tick * 3 - label.size.width, y - label.size.height / 2f))
    }
    val horizontalSteps = DefaultValues.NUM_HORIZONTAL_SCALE_LINES - 1
    for (i in 0..horizontalSteps) {
        val x = plot.width * i / horizontalSteps
        drawLine(Color.Black, Offset(x, plot.height + tick), Offset(x, plot.height + tick * 2))
        val value = -halfWidth + 2 * halfWidth * i / horizontalSteps
        val label = textMeasurer.measure("${value.roundToInt()}m", labelStyle)
        drawText(label, topLeft = Offset(x - label.size.width / 2f, plot.height + tick * 2))
    }
}
