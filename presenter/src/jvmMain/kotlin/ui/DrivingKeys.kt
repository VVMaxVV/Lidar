package ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.node.ModifierNodeElement
import model.sealedClass.Movements
import viewModel.SimulatorViewModel

/** Follows the keys that drive the robot. Repeated events of a held key change nothing. */
internal class DrivingKeys(private val viewModel: SimulatorViewModel) {
    private val held = mutableSetOf<Movements>()

    /** Whether the keys come to the window at all: not if the control with the focus is gone. */
    var hasFocus = false
        private set
    private val typing = mutableSetOf<Any>()
    private val isEnabled get() = hasFocus && typing.isEmpty()

    /** Goes to everything that gets the keys, a clicked button too. */
    val receiver = Modifier.onKeyEvent(::handle).onFocusChanged {
        hasFocus = it.hasFocus
        if (!isEnabled) releaseAll()
    }

    /** Goes to a text field: typing there never moves the robot. */
    val textField: Modifier = TextFieldElement(this)

    private fun setTyping(field: Any, isTyping: Boolean) {
        val hasChanged = if (isTyping) typing.add(field) else typing.remove(field)
        if (hasChanged && !isEnabled) releaseAll()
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

    private data class TextFieldElement(val keys: DrivingKeys) : ModifierNodeElement<TextFieldNode>() {
        override fun create() = TextFieldNode(keys)

        override fun update(node: TextFieldNode) {
            node.keys = keys
        }
    }

    private class TextFieldNode(var keys: DrivingKeys) :
        Modifier.Node(),
        FocusEventModifierNode {
        override fun onFocusEvent(focusState: FocusState) = keys.setTyping(this, focusState.hasFocus)

        // A field that is removed together with its panel does not tell that it has lost the focus
        override fun onDetach() = keys.setTyping(this, false)
    }
}
