package ui

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ui.theme.LidarTheme
import viewModel.SimulatorViewModel

/** The goal fields and the pad of the manual control. */
@Composable
internal fun DrivePanel(goal: GoalInput, viewModel: SimulatorViewModel, keys: DrivingKeys) {
    PanelSection("Goal") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CoordinateField("X", goal.x, goal::typeX, goal, keys, Modifier.weight(1f))
            CoordinateField("Y", goal.y, goal::typeY, goal, keys, Modifier.weight(1f))
        }
        TextButton("Set goal", goal::apply, Modifier.fillMaxWidth())
        Hint("Or click a point on the map.")
    }
    PanelSection("Manual control") {
        DrivePad(viewModel)
        Hint("The same keys work unless you are typing in a field.")
    }
}

@Composable
private fun CoordinateField(
    axis: String,
    value: String,
    onChange: (String) -> Unit,
    goal: GoalInput,
    keys: DrivingKeys,
    modifier: Modifier,
) {
    val colors = LidarTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier
            .then(keys.typingIn("goal $axis"))
            .onPreviewKeyEvent {
                val isEnter = it.key == Key.Enter || it.key == Key.NumPadEnter
                if (isEnter && it.type == KeyEventType.KeyDown) goal.apply()
                isEnter
            }
            .semantics {
                contentDescription = "Goal $axis"
                if (goal.isWrong) error("Enter a whole number")
            },
        textStyle = LidarTheme.body.copy(color = colors.ink),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        interactionSource = interactions,
        cursorBrush = SolidColor(colors.accent),
    ) { textField ->
        Row(
            Modifier
                .focusRing(isFocused)
                .border(1.dp, if (goal.isWrong) colors.goal else colors.line, LidarTheme.shape)
                .height(CONTROL_HEIGHT)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The name of the field says the same
            Text(axis, Modifier.clearAndSetSemantics {}, color = colors.muted)
            Box(Modifier.weight(1f)) { textField() }
        }
    }
}
