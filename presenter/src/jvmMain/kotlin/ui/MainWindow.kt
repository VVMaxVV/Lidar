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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import model.sealedClass.Movements
import org.koin.java.KoinJavaComponent.inject
import util.ui.Toast
import viewModel.SimulatorViewModel

private const val PARAMETERS_WIDTH_SHARE = 0.3f
private val PARAMETERS_MIN_WIDTH = 360.dp

// Height left for the controls under each canvas
private val NAVIGATION_HEIGHT = 200.dp
private val MAP_CONTROLS_HEIGHT = 260.dp
private val MIN_CANVAS_HEIGHT = 240.dp

class MainWindow {
    private val viewModel: SimulatorViewModel by inject(SimulatorViewModel::class.java)

    @Composable
    fun start() {
        // The only subscription to the simulator state.
        val state by viewModel.state.collectAsState()
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        // False while a text field has focus, so that typing there never moves the robot.
        var isDriving by remember { mutableStateOf(false) }
        val takeFocus = Modifier.pointerInput(Unit) { detectTapGestures { focus.requestFocus() } }

        MaterialTheme {
            BoxWithConstraints(
                Modifier.fillMaxSize()
                    .onKeyEvent { isDriving && handleKey(it) }
                    .focusRequester(focus)
                    .onFocusChanged { isDriving = it.isFocused }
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
                        LidarCanvas(state, takeFocus.heightIn(max = lidarHeight).testTag("lidar"))
                        NavigationPanel(state, viewModel)
                    }
                    Column(
                        Modifier.weight(0.75f).verticalScroll(rememberScrollState()).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MiniMap(state, takeFocus.padding(bottom = 16.dp).heightIn(max = mapHeight).testTag("map"))
                        MapPanel(state, viewModel)
                    }
                    Box(Modifier.width(parametersWidth).verticalScroll(rememberScrollState()).testTag("parameters")) {
                        LidarParametersPanel(viewModel)
                    }
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    Toast(state.message)
                }
            }
        }
    }

    private fun handleKey(event: KeyEvent): Boolean {
        val movement = when (event.key) {
            Key.A -> Movements.MoveLeft
            Key.D -> Movements.MoveRight
            Key.W -> Movements.MoveForward
            Key.S -> Movements.MoveBackward
            Key.DirectionRight -> Movements.RotateClockwise
            Key.DirectionLeft -> Movements.RotateCounterclockwise
            else -> return false
        }
        if (event.type == KeyEventType.KeyDown) viewModel.move(movement)
        return true
    }
}
