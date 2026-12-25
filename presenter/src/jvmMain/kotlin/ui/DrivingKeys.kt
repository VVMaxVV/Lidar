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

    private var hasFocus = false
    private val typing = mutableSetOf<String>()
    private val isEnabled get() = hasFocus && typing.isEmpty()

    /** Goes to everything that gets the keys, a clicked button too. */
    val receiver = Modifier.onKeyEvent(::handle).onFocusChanged {
        hasFocus = it.hasFocus
        if (!isEnabled) releaseAll()
    }

    /** Go to the parts of the window with text fields: typing there never moves the robot. */
    val goalFields = typingIn("goal")
    val parameterFields = typingIn("parameters")

    private fun typingIn(part: String) = Modifier.onFocusChanged {
        if (it.hasFocus) typing.add(part) else typing.remove(part)
        if (!isEnabled) releaseAll()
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
