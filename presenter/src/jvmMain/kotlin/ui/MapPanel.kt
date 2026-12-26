package ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import viewModel.SimulatorViewModel

/** The buttons of the locations and of the trajectory. */
@Composable
internal fun MapPanel(isTrajectoryVisible: Boolean, viewModel: SimulatorViewModel) {
    PanelSection("Location") {
        viewModel.locations.forEach { location ->
            TextButton(
                "Set ${location.name} location",
                onClick = { viewModel.setLocation(location) },
                Modifier.fillMaxWidth(),
            )
        }
    }
    PanelSection("Trajectory") {
        TextButton(
            if (isTrajectoryVisible) "Hide trajectory" else "Show trajectory",
            viewModel::toggleTrajectory,
            Modifier.fillMaxWidth(),
        )
        TextButton("Clear trajectory", viewModel::clearTrajectory, Modifier.fillMaxWidth())
    }
}
