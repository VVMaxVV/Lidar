package ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import model.LidarConfiguration
import model.Line
import model.Point
import model.Ray
import ui.theme.LidarTheme

private const val ARC_ALPHA = 0.4f

/**
 * What the sensor sees: it sits at the bottom centre and looks up.
 *
 * It gets only what it shows, so it is not drawn again when the robot has moved without a new scan.
 */
@Composable
internal fun SensorCanvas(
    view: LidarConfiguration?,
    seen: List<Point>,
    rays: List<Ray>,
    detections: List<Line>,
    modifier: Modifier = Modifier,
) {
    val colors = LidarTheme.colors
    val textMeasurer = rememberTextMeasurer()
    Canvas(modifier.clipToBounds()) {
        if (view == null) return@Canvas
        val scale = getSensorScale(view, size, this) { textMeasurer.measure(it, LidarTheme.small) }
        val viewport = scale.viewport

        drawSector(view, viewport.origin, scale.radii.last(), colors.background, Fill)
        if (seen.isNotEmpty()) {
            val area = pathThrough(listOf(viewport.origin) + seen.map(viewport::toScreen))
            drawPath(area, colors.accent, SEEN_ALPHA)
        }
        scale.radii.forEach { radius ->
            val style = Stroke(1.dp.toPx())
            drawSector(view, viewport.origin, radius, colors.muted.copy(alpha = ARC_ALPHA), style)
        }
        rays.forEach {
            drawLine(colors.accent, viewport.origin, viewport.toScreen(it.end), 1.dp.toPx(), alpha = RAY_ALPHA)
        }
        detections.forEach { (from, to) ->
            drawLine(colors.accent, viewport.toScreen(from), viewport.toScreen(to), 4.dp.toPx(), StrokeCap.Round)
        }
        scale.labels.forEach { drawText(it.text, colors.muted, it.topLeft) }
    }
}

/** The filled field of view up to the [radius], or only its arc. */
private fun DrawScope.drawSector(
    view: LidarConfiguration,
    center: Offset,
    radius: Float,
    color: Color,
    style: DrawStyle,
) {
    val fov = view.horizontalFov.toFloat()
    drawArc(
        color = color,
        startAngle = -90 - fov / 2,
        sweepAngle = fov,
        useCenter = style == Fill,
        topLeft = center - Offset(radius, radius),
        size = Size(2 * radius, 2 * radius),
        style = style,
    )
}
