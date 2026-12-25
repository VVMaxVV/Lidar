package ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.Button
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import util.consts.DefaultValues
import viewModel.SimulatorViewModel

private const val COUNTER_WIDTH = 250
private const val COUNTER_HORIZONTAL_PADDING = 12
private const val COUNTER_ITEM_VERTICAL_PADDING = 16
private const val ROOT_HORIZONTAL_PADDING = 32

private const val NUM_SECTORS_COUNTER_MIN_VALUE = 1
private const val NUM_SECTORS_COUNTER_MAX_VALUE = 32
private const val NUM_SECTORS_COUNTER_STEP_VALUE = 1

private const val HORIZONTAL_FOV_COUNTER_MIN_VALUE = 16
private const val HORIZONTAL_FOV_COUNTER_MAX_VALUE = 160
private const val HORIZONTAL_FOV_COUNTER_STEP_VALUE = 16

private const val APPARENT_LENGTH_COUNTER_MIN_VALUE = 1
private const val APPARENT_LENGTH_COUNTER_MAX_VALUE = 150
private const val APPARENT_LENGTH_COUNTER_STEP_VALUE = 1

private const val MEASURED_LENGTH_COUNTER_MIN_VALUE = 1
private const val MEASURED_LENGTH_COUNTER_MAX_VALUE = 150
private const val MEASURED_LENGTH_COUNTER_STEP_VALUE = 1

private const val COUNTER_DESCRIPTION_MAX_LINE = 2

/** @param fieldModifier gives the modifier of the text field with this name */
@Composable
internal fun LidarParametersPanel(viewModel: SimulatorViewModel, fieldModifier: (String) -> Modifier = { Modifier }) {
    var numberOfSectors by rememberSaveable { mutableStateOf<Number>(DefaultValues.DEFAULT_NUMBER_OF_SECTORS) }
    var fovCounter by rememberSaveable { mutableStateOf<Number>(DefaultValues.DEFAULT_HORIZONTAL_FOV) }
    var visibleRayLength by rememberSaveable { mutableStateOf<Number>(DefaultValues.DEFAULT_APPARENT_RAY_LENGTH) }
    var measuredRayLength by rememberSaveable { mutableStateOf<Number>(DefaultValues.DEFAULT_MEASURE_RAY_LENGTH) }
    Column {
        CounterRow("Number of sectors") { name, modifier ->
            Counter(
                name = name,
                startValue = DefaultValues.DEFAULT_NUMBER_OF_SECTORS,
                minValue = NUM_SECTORS_COUNTER_MIN_VALUE,
                maxValue = NUM_SECTORS_COUNTER_MAX_VALUE,
                step = NUM_SECTORS_COUNTER_STEP_VALUE,
                modifier = modifier,
                fieldModifier = fieldModifier("sectors"),
            ) {
                numberOfSectors = it
            }
        }
        CounterRow("Fov") { name, modifier ->
            Counter(
                name = name,
                startValue = DefaultValues.DEFAULT_HORIZONTAL_FOV,
                minValue = HORIZONTAL_FOV_COUNTER_MIN_VALUE,
                maxValue = HORIZONTAL_FOV_COUNTER_MAX_VALUE,
                step = HORIZONTAL_FOV_COUNTER_STEP_VALUE,
                modifier = modifier,
                fieldModifier = fieldModifier("fov"),
            ) {
                fovCounter = it
            }
        }
        CounterRow("Visible ray length") { name, modifier ->
            Counter(
                name = name,
                startValue = DefaultValues.DEFAULT_APPARENT_RAY_LENGTH,
                minValue = APPARENT_LENGTH_COUNTER_MIN_VALUE,
                maxValue = APPARENT_LENGTH_COUNTER_MAX_VALUE,
                step = APPARENT_LENGTH_COUNTER_STEP_VALUE,
                numberFormat = NumberFormat.Decimal(2),
                modifier = modifier,
                fieldModifier = fieldModifier("visible range"),
            ) {
                visibleRayLength = it
            }
        }
        CounterRow("Measured ray length") { name, modifier ->
            Counter(
                name = name,
                startValue = DefaultValues.DEFAULT_MEASURE_RAY_LENGTH,
                minValue = MEASURED_LENGTH_COUNTER_MIN_VALUE,
                maxValue = MEASURED_LENGTH_COUNTER_MAX_VALUE,
                step = MEASURED_LENGTH_COUNTER_STEP_VALUE,
                numberFormat = NumberFormat.Decimal(2),
                modifier = modifier,
                fieldModifier = fieldModifier("measured range"),
            ) {
                measuredRayLength = it
            }
        }
        Button(onClick = {
            viewModel.setupConfiguration(
                numberOfSectors.toInt(),
                fovCounter.toDouble(),
                measuredRayLength.toDouble(),
                visibleRayLength.toDouble(),
            )
        }) {
            Text(text = "Set config", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
}

/** The label of a value and its counter, which gets the same name. */
@Composable
private fun CounterRow(label: String, counter: @Composable (name: String, modifier: Modifier) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = COUNTER_ITEM_VERTICAL_PADDING.dp),
    ) {
        Text(label, Modifier.weight(1f), maxLines = COUNTER_DESCRIPTION_MAX_LINE)
        counter(label, Modifier.width(COUNTER_WIDTH.dp).padding(horizontal = COUNTER_HORIZONTAL_PADDING.dp))
    }
}
