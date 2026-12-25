package ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import util.ui.Toast
import viewModel.SimulatorViewModel

private const val PARAMETERS_WIDTH_SHARE = 0.3f
private val PARAMETERS_MIN_WIDTH = 360.dp

// Height left for the controls under each canvas
private val NAVIGATION_HEIGHT = 228.dp
private val MAP_CONTROLS_HEIGHT = 260.dp
private val MIN_CANVAS_HEIGHT = 240.dp

class MainWindow internal constructor(private val viewModel: SimulatorViewModel) {
    @Composable
    fun start() {
        // The only subscriptions to the view model.
        val state by viewModel.state.collectAsState()
        val message by viewModel.message.collectAsState()
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        val keys = remember { DrivingKeys(viewModel) }
        // Another window gets the keys now, their release too.
        val window = LocalWindowInfo.current
        LaunchedEffect(window) { snapshotFlow { window.isWindowFocused }.collect { if (!it) keys.releaseAll() } }
        val takeFocus = Modifier.pointerInput(Unit) { detectTapGestures { focus.requestFocus() } }

        MaterialTheme {
            BoxWithConstraints(
                Modifier.fillMaxSize()
                    .then(keys.receiver)
                    .focusRequester(focus)
                    .focusable(),
            ) {
                val parametersWidth = max(maxWidth * PARAMETERS_WIDTH_SHARE, PARAMETERS_MIN_WIDTH)
                val lidarHeight = max(maxHeight - NAVIGATION_HEIGHT, MIN_CANVAS_HEIGHT)
                val mapHeight = max(maxHeight - MAP_CONTROLS_HEIGHT, MIN_CANVAS_HEIGHT)
                Row {
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        LidarCanvas(
                            state.view,
                            state.sensorRays,
                            state.detections,
                            takeFocus.heightIn(max = lidarHeight).testTag("lidar"),
                        )
                        NavigationPanel(state, viewModel, keys.typingIn("goal"))
                    }
                    Column(
                        Modifier.weight(0.75f).verticalScroll(rememberScrollState()).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MiniMap(state, takeFocus.padding(bottom = 16.dp).heightIn(max = mapHeight).testTag("map"))
                        MapPanel(state.isTrajectoryVisible, viewModel)
                    }
                    Box(
                        Modifier
                            .width(parametersWidth)
                            .verticalScroll(rememberScrollState())
                            .testTag("parameters"),
                    ) {
                        LidarParametersPanel(viewModel, keys::typingIn)
                    }
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    Toast(message)
                }
            }
        }
    }
}
