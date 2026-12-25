package ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LocalTextStyle
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale

private const val BORDER_WIDTH = 1
private const val TEXT_FIELD_BORDER_WIDTH = 1
private const val ROUNDED_CORNER = 16
private const val TEXT_FIELD_VERTICAL_PADDING = 4

// The text field is wider than the buttons: it has to show values like 150.00
private const val BUTTON_WEIGHT = 1f
private const val TEXT_FIELD_WEIGHT = 1.5f
private val borderColor = Color.Black

/** @param name of the value, a screen reader tells the counters apart by it */
@Composable
internal fun Counter(
    name: String,
    startValue: Number = 0,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    minValue: Number = 0,
    maxValue: Number = Int.MAX_VALUE,
    step: Number = 1,
    textStyle: TextStyle = LocalTextStyle.current,
    numberFormat: NumberFormat = NumberFormat.IntegerFormat,
    onValueChanged: (Number) -> Unit,
) {
    var count by rememberSaveable { mutableStateOf(numberFormat.format(startValue.toDouble())) }
    // The last valid value, already within the limits.
    var value by rememberSaveable { mutableStateOf(startValue.toDouble()) }
    var isError by rememberSaveable { mutableStateOf(false) }

    fun accept(number: Double) {
        value = number.coerceIn(minValue.toDouble(), maxValue.toDouble())
        onValueChanged(numberFormat.toNumber(numberFormat.format(value)))
    }

    fun showValue() {
        count = numberFormat.format(value)
        isError = false
    }

    fun change(delta: Double) {
        accept(value + delta)
        showValue()
    }

    Row(
        modifier = modifier.border(BorderStroke(BORDER_WIDTH.dp, borderColor), RoundedCornerShape(ROUNDED_CORNER.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { change(-step.toDouble()) },
            modifier = Modifier.weight(BUTTON_WEIGHT),
        ) {
            Icon(Icons.Filled.Remove, contentDescription = "Decrement $name")
        }

        TextField(
            value = count,
            modifier = fieldModifier
                .onFocusChanged { if (!it.isFocused) showValue() }
                .border(TEXT_FIELD_BORDER_WIDTH.dp, borderColor)
                .padding(vertical = TEXT_FIELD_VERTICAL_PADDING.dp)
                .weight(TEXT_FIELD_WEIGHT)
                .semantics { contentDescription = name },
            keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Number),
            textStyle = textStyle,
            singleLine = true,
            colors = TextFieldDefaults.textFieldColors(
                backgroundColor = Color.Transparent,
                cursorColor = Color.Black,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Red,
            ),
            isError = isError,
            // The text is left as typed: "4" may be the beginning of "48".
            onValueChange = { newValue ->
                count = newValue
                val number = parseNumber(newValue, numberFormat)
                isError = number == null || number !in minValue.toDouble()..maxValue.toDouble()
                number?.let(::accept)
            },
        )

        IconButton(
            onClick = { change(step.toDouble()) },
            modifier = Modifier.weight(BUTTON_WEIGHT),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Increment $name")
        }
    }
}

internal sealed class NumberFormat {
    abstract fun format(value: Number): String
    abstract fun toNumber(value: String): Number

    object IntegerFormat : NumberFormat() {
        override fun format(value: Number): String = value.toInt().toString()
        override fun toNumber(value: String): Number = value.toInt()
    }

    data class Decimal(val fractionDigits: Int) : NumberFormat() {
        override fun format(value: Number): String = "%.${fractionDigits}f".format(Locale.US, value)
        override fun toNumber(value: String): Number = value.toDouble()
    }
}
