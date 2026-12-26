package ui

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ui.theme.LidarTheme
import viewModel.LidarParameter
import viewModel.LidarSettings
import viewModel.SimulatorViewModel

/** What is typed in the field of the [parameter], maybe not a possible value yet. */
private data class Typed(val parameter: LidarParameter, val text: String)

/**
 * The parameters of the lidar. Every change is applied at once.
 *
 * @param takeFocus gives the keys back to the window
 */
@Composable
internal fun LidarPanel(viewModel: SimulatorViewModel, keys: DrivingKeys, takeFocus: () -> Unit) {
    val settings by viewModel.lidar.collectAsState()
    var typed by remember { mutableStateOf<Typed?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        LidarParameter.entries.forEach { parameter ->
            val value = parameter.of(settings)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                NumberRow(
                    parameter,
                    text = typed?.takeIf { it.parameter == parameter }?.text ?: "$value",
                    onType = { text ->
                        typed = Typed(parameter, text)
                        parameter.parse(text)?.let { number -> viewModel.changeLidar { parameter.set(it, number) } }
                    },
                    onLeave = { if (typed?.parameter == parameter) typed = null },
                    keys,
                )
                Slider(
                    parameter.title,
                    value,
                    stateText = parameter.stateText(value),
                    parameter.range,
                    parameter.step,
                    onPress = takeFocus,
                    onChange = { number ->
                        typed = null
                        viewModel.changeLidar { parameter.set(it, number) }
                    },
                    onStep = { isUp ->
                        viewModel.changeLidar { if (isUp) parameter.stepUp(it) else parameter.stepDown(it) }
                    },
                )
            }
        }
        TextButton(
            "Reset to defaults",
            onClick = {
                typed = null
                viewModel.changeLidar { LidarSettings() }
            },
            Modifier.fillMaxWidth(),
        )
    }
}

/**
 * The value to apply for a typed [text]. A number above the range means the highest value, however long it is.
 * Null if it is not a whole number, or below the range: that can be the start of a longer one.
 */
private fun LidarParameter.parse(text: String): Int? {
    if (text.isEmpty() || text.any { it !in '0'..'9' }) return null
    return text.toBigInteger().min(range.last.toBigInteger()).toInt().takeIf { it in range }
}

private fun LidarParameter.stateText(value: Int) = if (unit == "°") "$value°" else "$value $unit".trim()

/** The name of the [parameter] and its value in a field. */
@Composable
private fun NumberRow(
    parameter: LidarParameter,
    text: String,
    onType: (String) -> Unit,
    onLeave: () -> Unit,
    keys: DrivingKeys,
) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        // The name of the field says the same
        Text(parameter.title, Modifier.weight(1f).clearAndSetSemantics {}, style = LidarTheme.medium)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            NumberField(
                text,
                onType,
                Modifier
                    .then(keys.typingIn("lidar ${parameter.title}"))
                    .onFocusChanged { if (!it.hasFocus) onLeave() }
                    .semantics { contentDescription = parameter.title },
            )
            // The slider says the value with its unit
            Text(parameter.unit, Modifier.width(14.dp).clearAndSetSemantics {}, color = LidarTheme.colors.muted)
        }
    }
}

@Composable
private fun NumberField(text: String, onType: (String) -> Unit, modifier: Modifier) {
    val colors = LidarTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    BasicTextField(
        value = text,
        onValueChange = onType,
        modifier = modifier,
        textStyle = LidarTheme.body.copy(color = colors.ink, textAlign = TextAlign.End),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        interactionSource = interactions,
        cursorBrush = SolidColor(colors.accent),
    ) { textField ->
        Box(
            Modifier
                .focusRing(isFocused, LidarTheme.smallShape)
                .border(1.dp, colors.line, LidarTheme.smallShape)
                .size(52.dp, 32.dp)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterEnd,
        ) { textField() }
    }
}
