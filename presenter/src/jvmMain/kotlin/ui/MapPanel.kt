package ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import model.Line
import model.Location
import ui.theme.LidarTheme
import util.Viewport
import viewModel.SimulatorViewModel

private const val CARDS_IN_ROW = 2
private val CARD_GAP = 8.dp

/** The locations and the way behind the robot. */
@Composable
internal fun MapPanel(location: Location?, isTrajectoryVisible: Boolean, viewModel: SimulatorViewModel) {
    PanelSection("Location") {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(CARD_GAP)) {
            viewModel.locations.chunked(CARDS_IN_ROW).forEach { row ->
                // As high as the card with the longest name
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
                    row.forEach {
                        LocationCard(it, it == location, Modifier.weight(1f).fillMaxHeight()) {
                            viewModel.setLocation(it)
                        }
                    }
                    // The last card is as wide as the others
                    repeat(CARDS_IN_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    PanelSection("Trajectory") {
        Switch("Show on map", isTrajectoryVisible, viewModel::showTrajectory)
        TextButton("Clear trajectory", viewModel::clearTrajectory, Modifier.fillMaxWidth())
    }
}

/** A click on the chosen one works too: it starts the location again. */
@Composable
private fun LocationCard(location: Location, isSelected: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    val colors = LidarTheme.colors
    val interactions = remember { MutableInteractionSource() }
    Column(
        modifier
            .buttonLook(
                interactions,
                background = if (isSelected) colors.soft else colors.surface,
                border = if (isSelected) colors.accent else colors.line,
            )
            .selectable(isSelected, interactions, indication = null, role = Role.RadioButton, onClick = onSelect)
            .defaultMinSize(minHeight = 96.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Thumbnail(location.walls)
        Text(location.name, style = LidarTheme.smallMedium, textAlign = TextAlign.Center)
    }
}

/** All the [walls] of a location. They become a path once, not for every frame. */
@Composable
private fun Thumbnail(walls: List<Line>) {
    val color = LidarTheme.colors.ink
    Spacer(
        Modifier.size(56.dp, 52.dp).drawWithCache {
            val width = 2.dp.toPx()
            val viewport = Viewport.around(boundsOf(walls), size, margin = width)
            val path = Path()
            walls.forEach { wall ->
                viewport.toScreen(wall.startPoint).let { path.moveTo(it.x, it.y) }
                viewport.toScreen(wall.endPoint).let { path.lineTo(it.x, it.y) }
            }
            onDrawBehind { drawPath(path, color, style = Stroke(width, cap = StrokeCap.Square)) }
        },
    )
}
