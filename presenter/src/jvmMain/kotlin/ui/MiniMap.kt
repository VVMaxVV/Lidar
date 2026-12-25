package ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import util.Viewport
import viewModel.SimulatorState

private const val WORLD_HALF_EXTENT = 50f

/** The location seen from above, world (0, 0) in the middle. */
@Composable
internal fun MiniMap(state: SimulatorState, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1f).clipToBounds().background(Color.Black)) {
        val viewport = Viewport.centered(size, WORLD_HALF_EXTENT)
        state.walls.forEach {
            drawLine(Color.White, viewport.toScreen(it.startPoint), viewport.toScreen(it.endPoint), 3.dp.toPx())
        }
        state.worldRays.forEach {
            drawLine(Color.White, viewport.toScreen(it.start), viewport.toScreen(it.end), 0.6.dp.toPx())
        }
        if (state.isTrajectoryVisible) {
            // The trajectory gets a point only after some distance, so the last part goes to the robot itself.
            (state.trajectory + listOfNotNull(state.position?.currentCoordinates)).zipWithNext { from, to ->
                drawLine(Color.Blue, viewport.toScreen(from), viewport.toScreen(to), 3.dp.toPx())
            }
        }
        state.goal?.let { drawMarker(viewport.toScreen(it), Color.Red) }
        state.position?.let { drawMarker(viewport.toScreen(it.currentCoordinates), Color.Green) }
    }
}

private fun DrawScope.drawMarker(center: Offset, color: Color) =
    drawCircle(color, radius = 3.dp.toPx(), center = center)
