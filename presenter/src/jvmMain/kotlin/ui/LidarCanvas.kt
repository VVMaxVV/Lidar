package ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import model.LidarConfiguration
import model.Line
import model.Ray
import util.Viewport
import util.consts.DefaultValues
import util.getX
import kotlin.math.min
import kotlin.math.roundToInt

private const val PLOT_ASPECT_RATIO = 1.5f
private val LEFT_AXIS = 64.dp
private val BOTTOM_AXIS = 40.dp
private val PADDING = 16.dp

// Room for half of the last label under the plot
private val RIGHT_PADDING = 24.dp
private val TICK = 8.dp
private val labelStyle = TextStyle(fontSize = 16.sp)

/**
 * What the sensor sees: it sits at the bottom centre and looks up.
 *
 * It gets only what it shows, so it is not drawn again when the robot has moved without a new scan.
 */
@Composable
internal fun LidarCanvas(
    view: LidarConfiguration?,
    rays: List<Ray>,
    detections: List<Line>,
    modifier: Modifier = Modifier,
) {
    // Room for every axis label: with fewer places each draw lays all of them out again
    val textMeasurer = rememberTextMeasurer(
        cacheSize = DefaultValues.NUM_VERTICAL_SCALE_LINES + DefaultValues.NUM_HORIZONTAL_SCALE_LINES,
    )
    Canvas(modifier.fitPlot()) {
        val plot = Size(
            width = size.width - (LEFT_AXIS + RIGHT_PADDING).toPx(),
            height = size.height - (PADDING + BOTTOM_AXIS).toPx(),
        )
        translate(LEFT_AXIS.toPx(), PADDING.toPx()) {
            drawRect(Color.Black, size = plot)

            if (view == null) return@translate
            val depth = view.maxRange.toFloat()
            val halfWidth = getX(view.maxRange, 90 - view.horizontalFov / 2).toFloat()

            drawAxes(textMeasurer, plot, halfWidth, depth)
            clipRect(0f, 0f, plot.width, plot.height) {
                drawScan(rays, detections, Viewport.sensor(plot, halfWidth, depth))
            }
        }
    }
}

/** The biggest plot with its axes that fits, the plot keeps its aspect ratio. */
private fun Modifier.fitPlot() = layout { measurable, constraints ->
    val axisWidth = (LEFT_AXIS + RIGHT_PADDING).roundToPx()
    val axisHeight = (PADDING + BOTTOM_AXIS).roundToPx()
    var plotWidth = constraints.maxWidth - axisWidth
    if (constraints.hasBoundedHeight) {
        plotWidth = min(plotWidth, ((constraints.maxHeight - axisHeight) * PLOT_ASPECT_RATIO).toInt())
    }
    plotWidth = plotWidth.coerceAtLeast(0)
    val height = (plotWidth / PLOT_ASPECT_RATIO).roundToInt() + axisHeight
    val placeable = measurable.measure(Constraints.fixed(plotWidth + axisWidth, height))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

private fun DrawScope.drawScan(rays: List<Ray>, detections: List<Line>, viewport: Viewport) {
    rays.forEach {
        drawLine(DefaultValues.raysColor, viewport.toScreen(it.start), viewport.toScreen(it.end))
    }
    detections.forEach { (from, to) ->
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
