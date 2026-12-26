package ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import model.sealedClass.Movements
import viewModel.SimulatorViewModel

/** Follows the keys that drive the robot. Repeated events of a held key change nothing. */
internal class DrivingKeys(private val viewModel: SimulatorViewModel) {
    private val held = mutableSetOf<Movements>()

    /** Whether the keys come to the window at all: not if the control with the focus is gone. */
    var hasFocus = false
        private set
    private val typing = mutableSetOf<String>()
    private var isFocusMoving = false
    private val isEnabled get() = hasFocus && typing.isEmpty()

    /** Goes to everything that gets the keys, a clicked button too. */
    val receiver = Modifier.onKeyEvent(::handle).onFocusChanged {
        hasFocus = it.hasFocus
        releaseIfDisabled()
    }

    /** Goes to the text field with this name: typing there never moves the robot. */
    fun typingIn(field: String) = Modifier.onFocusChanged {
        if (it.hasFocus) typing.add(field) else typing.remove(field)
        releaseIfDisabled()
    }

    /** For a [move] of the focus to the window itself: on the way nothing has it, but a held key must go on. */
    fun keepDuring(move: () -> Unit) {
        isFocusMoving = true
        move()
        isFocusMoving = false
        releaseIfDisabled()
    }

    private fun releaseIfDisabled() {
        if (!isEnabled && !isFocusMoving) releaseAll()
    }

    private fun handle(event: KeyEvent): Boolean {
        val movement = when (event.key) {
            Key.A -> Movements.MoveLeft
            Key.D -> Movements.MoveRight
            Key.W -> Movements.MoveForward
            Key.S -> Movements.MoveBackward
            Key.DirectionRight -> Movements.RotateClockwise
            Key.DirectionLeft -> Movements.RotateCounterclockwise
            else -> return false
        }
        if (!isEnabled) return false
        when (event.type) {
            KeyEventType.KeyDown -> if (held.add(movement)) viewModel.press(movement)
            KeyEventType.KeyUp -> if (held.remove(movement)) viewModel.release(movement)
        }
        return true
    }

    /** The release of a held key may go elsewhere, so the robot stops now. */
    fun releaseAll() {
        held.clear()
        viewModel.releaseAll()
    }
}
