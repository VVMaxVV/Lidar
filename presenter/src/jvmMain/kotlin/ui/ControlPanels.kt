package ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Button
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import model.Position
import viewModel.SimulatorState
import viewModel.SimulatorViewModel

/** Current position, autopilot button and goal fields. */
@Composable
internal fun NavigationPanel(state: SimulatorState, viewModel: SimulatorViewModel) {
    PositionRow(state.position)
    Button(onClick = viewModel::toggleMoveToGoal, modifier = Modifier.fillMaxWidth()) {
        Text(state.movement.buttonText)
    }
    var goalX by remember { mutableStateOf("") }
    var goalY by remember { mutableStateOf("") }
    Row(Modifier.fillMaxWidth()) {
        CoordinateField("x:", goalX, Modifier.weight(1f)) { goalX = it }
        CoordinateField("y:", goalY, Modifier.weight(1f)) { goalY = it }
    }
    Button(onClick = { viewModel.setGoal(goalX, goalY) }) {
        Text("Set goal by coordinate", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
private fun PositionRow(position: Position?) {
    // Float hides the noise of trigonometry: 0.9999999999999998 is shown as 1
    val x = position?.currentCoordinates?.x?.toFloat()?.toInt()
    val y = position?.currentCoordinates?.y?.toFloat()?.toInt()
    val angle = position?.currentTiltAngle?.degrees?.toInt()?.let { (360 - it) % 360 }
    Row {
        listOf("x: $x", "y: $y", "Angle: $angle°").forEach {
            Text(
                text = it,
                modifier = Modifier.weight(1f).border(1.dp, Color.Black).padding(vertical = 4.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CoordinateField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    TextField(
        value = value,
        onValueChange = { text -> onChange(text.filter { it.isDigit() || it == '-' }) },
        modifier = modifier.padding(horizontal = 20.dp),
        label = { Text(label) },
        isError = value.isNotEmpty() && value.toIntOrNull() == null,
    )
}

// Less than usual: two buttons share the width of the map, and their words must not be broken
private val TRAJECTORY_BUTTON_PADDING = PaddingValues(horizontal = 8.dp, vertical = 8.dp)

/** Trajectory and location buttons under the mini map. */
@Composable
internal fun MapPanel(state: SimulatorState, viewModel: SimulatorViewModel) {
    Column {
        Row {
            Button(
                onClick = viewModel::toggleTrajectory,
                modifier = Modifier.weight(1f),
                contentPadding = TRAJECTORY_BUTTON_PADDING,
            ) {
                Text(
                    if (state.isTrajectoryVisible) "Hide trajectory" else "Show trajectory",
                    textAlign = TextAlign.Center,
                )
            }
            Button(
                onClick = viewModel::clearTrajectory,
                modifier = Modifier.weight(1f),
                contentPadding = TRAJECTORY_BUTTON_PADDING,
            ) {
                Text("Clear trajectory", textAlign = TextAlign.Center)
            }
        }
        viewModel.locations.forEach { location ->
            Button(onClick = { viewModel.setLocation(location) }) {
                Text("Set ${location.name} location", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
    }
}
