package ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import model.sealedClass.Movements
import ui.theme.LidarTheme
import viewModel.ControlSource
import viewModel.SimulatorViewModel

private class PadButton(val key: String, val label: String, val name: String, val movement: Movements)

private val PAD = listOf(
    listOf(
        PadButton("←", "Turn", "Turn left", Movements.RotateCounterclockwise),
        PadButton("W", "Forward", "Move forward", Movements.MoveForward),
        PadButton("→", "Turn", "Turn right", Movements.RotateClockwise),
    ),
    listOf(
        PadButton("A", "Left", "Move left", Movements.MoveLeft),
        PadButton("S", "Back", "Move back", Movements.MoveBackward),
        PadButton("D", "Right", "Move right", Movements.MoveRight),
    ),
)

/** The driving keys as buttons, placed like on the keyboard. */
@Composable
internal fun DrivePad(viewModel: SimulatorViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PAD.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { PadKey(it, viewModel, Modifier.weight(1f)) }
            }
        }
    }
}

/** Drives the robot while it is held, a short click moves the robot a little. */
@Composable
private fun PadKey(button: PadButton, viewModel: SimulatorViewModel, modifier: Modifier) {
    val colors = LidarTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val focus = remember { FocusRequester() }
    val tap = {
        viewModel.press(button.movement, ControlSource.PAD)
        viewModel.release(button.movement, ControlSource.PAD)
    }
    Column(
        modifier
            .buttonLook(interactions, colors.surface, colors.line)
            .hoverable(interactions)
            .pointerInput(button) {
                awaitEachGesture {
                    awaitFirstDown()
                    // Takes the focus from a text field, so that the keys work after the click too
                    focus.requestFocus()
                    viewModel.press(button.movement, ControlSource.PAD)
                    // Also when the button is removed while it is held
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        viewModel.release(button.movement, ControlSource.PAD)
                    }
                }
            }
            .onKeyEvent {
                val isActivation = it.key in ACTIVATION_KEYS
                // A held key repeats this event, so the robot goes on and nothing has to be released later
                if (isActivation && it.type == KeyEventType.KeyDown) tap()
                isActivation
            }
            .focusRequester(focus)
            .focusable(interactionSource = interactions)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = button.name
                onClick {
                    tap()
                    true
                }
            }
            .height(60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // The name of the button says the same
        Text(button.key, Modifier.clearAndSetSemantics {}, style = LidarTheme.strong)
        Text(button.label, Modifier.clearAndSetSemantics {}, color = colors.muted, style = LidarTheme.small)
    }
}

private val ACTIVATION_KEYS = setOf(Key.Enter, Key.NumPadEnter, Key.Spacebar)
