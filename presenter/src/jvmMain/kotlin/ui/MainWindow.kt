package ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import model.sealedClass.Movements
import org.koin.java.KoinJavaComponent.inject
import util.ui.Toast
import viewModel.SimulatorViewModel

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
            Box(
                Modifier.fillMaxSize()
                    .onKeyEvent { isDriving && handleKey(it) }
                    .focusRequester(focus)
                    .onFocusChanged { isDriving = it.isFocused }
                    .focusable(),
            ) {
                Row {
                    Column(Modifier.weight(1f)) {
                        LidarCanvas(state, takeFocus)
                        NavigationPanel(state, viewModel)
                    }
                    Column(
                        Modifier.weight(0.75f).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MiniMap(state, takeFocus.padding(bottom = 16.dp))
                        MapPanel(state, viewModel)
                    }
                    Box(Modifier.weight(0.75f)) {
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
