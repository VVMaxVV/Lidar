package ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.onClick
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clipToBounds
import util.Viewport
import viewModel.MiniMapViewModel
import viewModel.NavigationViewModel
import viewModel.RefreshContentCanvasViewModel

private const val WORLD_HALF_EXTENT = 50f

internal class MiniMapFragment(
    private val miniMapViewModel: MiniMapViewModel,
    private val refreshContentCanvasViewModel: RefreshContentCanvasViewModel,
    private val navigationViewModel: NavigationViewModel
) {
    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    fun display() {
        val requester = remember { FocusRequester() }
        refreshContentCanvasViewModel.addFocus(requester)
        LaunchedEffect(Unit) { requester.requestFocus() }
        Box(
            Modifier.fillMaxWidth().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                Modifier.size(400.dp).clipToBounds().background(Color.Black)
                    .focusRequester(requester)
                    .focusable()
                    .onClick { requester.requestFocus() }
            ) {
                val viewport = Viewport.centered(size, WORLD_HALF_EXTENT)
                drawObstacles(viewport)
                drawRays(viewport)
                drawTrajectory(viewport)
                drawGoalPoint(viewport)
                drawCurrentPosition(viewport)
            }
        }
    }

    private fun DrawScope.drawObstacles(viewport: Viewport) {
        miniMapViewModel.fetchObstacles()
        miniMapViewModel.obstaclesList.value.forEach {
            drawLine(Color.White, viewport.toScreen(it.start), viewport.toScreen(it.end), 3.dp.toPx())
        }
    }

    private fun DrawScope.drawCurrentPosition(viewport: Viewport) {
        navigationViewModel.currentPosition.value?.currentCoordinates?.let {
            val center = viewport.toScreen(Offset(it.x.toFloat(), it.y.toFloat()))
            drawCircle(Color.Green, 3.dp.toPx(), center)
        }
    }

    private fun DrawScope.drawGoalPoint(viewport: Viewport) {
        navigationViewModel.goalPoint.value?.let {
            drawCircle(Color.Red, 3.dp.toPx(), viewport.toScreen(Offset(it.x.toFloat(), it.y.toFloat())))
        }
    }

    private fun DrawScope.drawRays(viewport: Viewport) {
        miniMapViewModel.apply {
            fetchRays()
            rayListState.value.forEach {
                drawLine(Color.White, viewport.toScreen(it.start), viewport.toScreen(it.end), 0.6.dp.toPx())
            }
        }
        miniMapViewModel.fetchRays()
    }

    private fun DrawScope.drawTrajectory(viewport: Viewport) {
        if (miniMapViewModel.isTrajectoryVisible.value) {
            miniMapViewModel.trajectory.value.map {
                viewport.toScreen(Offset(it.x.toFloat(), it.y.toFloat()))
            }.also {
                drawPoints(it, PointMode.Polygon, Color.Blue, 3.dp.toPx())
            }
        }
    }
}
