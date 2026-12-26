package ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import model.Line
import model.Point
import util.Viewport
import viewModel.SimulatorState
import kotlin.math.abs

/** Units from the middle of the map to its edges: all the walls with a margin, but not less than the minimum. */
private const val MIN_HALF_EXTENT = 50f
private const val MARGIN_SHARE = 0.05f

/** The location seen from above, world (0, 0) in the middle. */
@Composable
internal fun MiniMap(state: SimulatorState, modifier: Modifier = Modifier) {
    val walls = state.location?.walls.orEmpty()
    // Calculated again only for another location, not for every frame
    val halfExtent = remember(state.location) { getHalfExtent(walls) }
    Canvas(modifier.aspectRatio(1f).clipToBounds().background(Color.Black)) {
        val viewport = Viewport.centered(size, halfExtent)
        walls.forEach {
            drawLine(Color.White, viewport.toScreen(it.startPoint), viewport.toScreen(it.endPoint), 3.dp.toPx())
        }
        state.worldRays.forEach {
            drawLine(Color.White, viewport.toScreen(it.start), viewport.toScreen(it.end), 0.6.dp.toPx())
        }
        if (state.isTrajectoryVisible) {
            // The trajectory gets a point only after some distance, so the last part goes to the robot itself.
            drawWay(state.trajectory + listOfNotNull(state.position?.currentCoordinates), viewport, Color.Blue, 3.dp)
        }
        // Shown even if the trajectory is hidden: it is there only while the autopilot drives.
        if (state.plannedPath.isNotEmpty()) {
            drawWay(listOfNotNull(state.position?.currentCoordinates) + state.plannedPath, viewport, Color.Yellow, 2.dp)
        }
        state.goal?.let { drawMarker(viewport.toScreen(it), Color.Red) }
        state.position?.let { drawMarker(viewport.toScreen(it.currentCoordinates), Color.Green) }
    }
}

private fun getHalfExtent(walls: List<Line>): Float {
    val furthest = walls.flatMap { listOf(it.startPoint, it.endPoint) }.maxOfOrNull { maxOf(abs(it.x), abs(it.y)) }
    return maxOf(MIN_HALF_EXTENT, (furthest ?: 0.0).toFloat() * (1 + MARGIN_SHARE))
}

private fun DrawScope.drawWay(points: List<Point>, viewport: Viewport, color: Color, width: Dp) =
    points.zipWithNext { from, to -> drawLine(color, viewport.toScreen(from), viewport.toScreen(to), width.toPx()) }

private fun DrawScope.drawMarker(center: Offset, color: Color) =
    drawCircle(color, radius = 3.dp.toPx(), center = center)
