package ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import model.Line
import model.Point
import model.Position
import model.Ray
import ui.theme.LidarColors
import ui.theme.LidarTheme
import util.Viewport
import viewModel.SimulatorState

internal const val SEEN_ALPHA = 0.09f
internal const val RAY_ALPHA = 0.3f
private const val CELL_ALPHA = 0.2f

/** The size of a unit for the markers: in a large location they are bigger than in reality. */
private val MIN_MARKER_UNIT = 6.dp
private val MAX_MARKER_UNIT = 12.dp

/** Calculated again only for another location, not for every frame. */
@Composable
internal fun rememberMapScales(walls: List<Line>): MapScales {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(walls, density, textMeasurer) {
        MapScales(walls, density) { textMeasurer.measure(it, LidarTheme.small) }
    }
}

/** The location seen from above. */
@Composable
internal fun MapCanvas(
    state: SimulatorState,
    modifier: Modifier = Modifier,
    exploredCells: List<Point> = emptyList(),
    scales: MapScales = rememberMapScales(state.location?.walls.orEmpty()),
) {
    val colors = LidarTheme.colors
    val trajectory = remember { WayPath() }
    val cells = remember { CellsImage() }
    DisposableEffect(cells) { onDispose(cells::clear) }
    Canvas(modifier.clipToBounds()) {
        val scale = scales.at(size)
        val viewport = scale.viewport
        val robot = state.position?.currentCoordinates?.let(viewport::toScreen)

        drawPath(scale.grid, colors.grid, style = Stroke(1.dp.toPx()))
        if (state.areExploredCellsVisible && exploredCells.isNotEmpty()) {
            cells.draw(this, exploredCells, viewport, colors.muted.copy(alpha = CELL_ALPHA))
        } else {
            cells.clear()
        }
        drawScan(state.worldRays, viewport, colors)
        if (state.isTrajectoryVisible && state.trajectory.isNotEmpty()) {
            val width = 2.5.dp.toPx()
            val style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(trajectory.get(state.trajectory, viewport), colors.accent, style = style)
            // The trajectory gets a point only after some distance, so the last part goes to the robot itself.
            robot?.let {
                drawLine(colors.accent, viewport.toScreen(state.trajectory.last()), it, width, StrokeCap.Round)
            }
        }
        state.location?.walls?.forEach {
            val from = viewport.toScreen(it.startPoint)
            drawLine(colors.ink, from, viewport.toScreen(it.endPoint), 3.dp.toPx(), StrokeCap.Square)
        }
        // Shown even if the trajectory is hidden: it is there only while the autopilot drives.
        if (state.isPlannedPathVisible && state.plannedPath.isNotEmpty()) {
            drawPlan(state.plannedPath.map(viewport::toScreen), robot, colors)
        }

        val markerUnit = viewport.scale.coerceIn(MIN_MARKER_UNIT.toPx(), MAX_MARKER_UNIT.toPx())
        state.goal?.let { drawGoal(viewport.toScreen(it), markerUnit, colors) }
        state.position?.let { drawRobot(it, viewport, markerUnit, colors) }
        scale.labels.forEach { drawText(it.text, colors.muted, it.topLeft) }
    }
}

private fun DrawScope.drawScan(rays: List<Ray>, viewport: Viewport, colors: LidarColors) {
    if (rays.isEmpty()) return
    val seen = pathThrough(listOf(viewport.toScreen(rays.first().start)) + rays.map { viewport.toScreen(it.end) })
    drawPath(seen, colors.accent, SEEN_ALPHA)
    rays.forEach {
        val start = viewport.toScreen(it.start)
        drawLine(colors.accent, start, viewport.toScreen(it.end), 1.dp.toPx(), alpha = RAY_ALPHA)
    }
}

private fun DrawScope.drawPlan(points: List<Offset>, robot: Offset?, colors: LidarColors) {
    // From the goal to the robot: so the dashes stand still while the robot drives over them
    val way = pathThrough((listOfNotNull(robot) + points).asReversed())
    val dashes = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
    drawPath(way, colors.goal, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round, pathEffect = dashes))
}

private fun DrawScope.drawGoal(center: Offset, unit: Float, colors: LidarColors) {
    drawCircle(colors.surface, 1.1f * unit, center)
    drawCircle(colors.goal, 1.1f * unit, center, style = Stroke(2.5.dp.toPx()))
    drawCircle(colors.goal, 0.4f * unit, center)
}

/** An arrow that points where the robot looks. */
private fun DrawScope.drawRobot(position: Position, viewport: Viewport, unit: Float, colors: LidarColors) {
    val center = viewport.toScreen(position.currentCoordinates)
    val arrow = pathThrough(
        listOf(Offset(0f, -1.5f), Offset(1.1f, 1.2f), Offset(0f, 0.6f), Offset(-1.1f, 1.2f)).map { center + it * unit },
    ).apply(Path::close)
    // The heading is counted counterclockwise, the canvas turns clockwise
    rotate(-position.currentTiltAngle.degrees.toFloat(), center) {
        drawPath(arrow, colors.accent)
        drawPath(arrow, colors.surface, style = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round))
    }
}
