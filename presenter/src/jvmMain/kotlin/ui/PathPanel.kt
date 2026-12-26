package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ui.theme.LidarTheme
import viewModel.PathAlgorithm
import viewModel.SimulatorState
import viewModel.SimulatorViewModel

/** The algorithm of the autopilot and what the map shows of its work. */
@Composable
internal fun PathPanel(state: SimulatorState, exploredCells: Int, viewModel: SimulatorViewModel) {
    PanelSection("Algorithm") {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PathAlgorithm.entries.forEach { algorithm ->
                val isSelected = algorithm == state.algorithm
                val result = if (isSelected) resultText(state, exploredCells) else null
                AlgorithmCard(algorithm, isSelected, result) { viewModel.selectAlgorithm(algorithm) }
            }
        }
    }
    PanelSection("Show on map", gap = 8.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Switch("Planned path", state.isPlannedPathVisible, viewModel::showPlannedPath)
            Switch("Explored cells", state.areExploredCellsVisible, viewModel::showExploredCells)
        }
    }
}

/** How long the rest of the path is and how much was searched for it, or null if there is no path now. */
internal fun resultText(state: SimulatorState, exploredCells: Int): String? {
    val length = pathLength(state.position, state.plannedPath) ?: return null
    return if (exploredCells == 0) null else "$length m · $exploredCells cells"
}

@Composable
private fun AlgorithmCard(algorithm: PathAlgorithm, isSelected: Boolean, result: String?, onSelect: () -> Unit) {
    val colors = LidarTheme.colors
    val interactions = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .buttonLook(
                interactions,
                background = if (isSelected) colors.soft else colors.surface,
                border = if (isSelected) colors.accent else colors.line,
            )
            .selectable(isSelected, interactions, indication = null, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioMark(isSelected, Modifier.padding(top = 2.dp))
        Column {
            Text(algorithm.title, style = LidarTheme.strong)
            Hint(algorithm.about)
            Box(Modifier.padding(top = 4.dp)) {
                // The robot plans only while it drives
                if (result == null) Hint("Shown during a drive") else Text(result, style = LidarTheme.hintMedium)
            }
        }
    }
}

@Composable
private fun RadioMark(isSelected: Boolean, modifier: Modifier) {
    val color = if (isSelected) LidarTheme.colors.accent else LidarTheme.colors.muted
    Box(modifier.size(16.dp).border(2.dp, color, CircleShape), contentAlignment = Alignment.Center) {
        if (isSelected) Box(Modifier.size(8.dp).background(color, CircleShape))
    }
}
