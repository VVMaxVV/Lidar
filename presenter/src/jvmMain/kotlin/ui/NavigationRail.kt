package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import ui.theme.LidarIcons
import ui.theme.LidarTheme

private val RAIL_WIDTH = 72.dp

/** The buttons of the panels and of the theme. The button of the open panel closes it. */
@Composable
internal fun NavigationRail(layout: WindowLayout) {
    val colors = LidarTheme.colors
    Column(
        Modifier
            .testTag("rail")
            .semantics {
                contentDescription = "Sections"
                isTraversalGroup = true
            }
            .width(RAIL_WIDTH)
            .fillMaxHeight()
            .background(colors.background)
            .edgeLine(Edge.END, colors.line)
            .padding(horizontal = 8.dp),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Panel.entries.forEach { panel ->
                RailButton(panel, isOpen = layout.panel == panel) { layout.togglePanel(panel) }
            }
        }
        // Does not scroll, so it is always there
        ThemeButton(layout)
    }
}

@Composable
private fun ThemeButton(layout: WindowLayout) {
    val interactions = remember { MutableInteractionSource() }
    Box(
        Modifier
            .padding(bottom = 12.dp)
            .fillMaxWidth()
            .buttonLook(interactions, Color.Transparent)
            .clickable(interactions, indication = null, role = Role.Button, onClick = layout::toggleTheme)
            .semantics { stateDescription = if (layout.isDark) "Dark" else "Light" }
            .height(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            LidarIcons.Theme,
            "Switch light or dark theme",
            Modifier.size(20.dp),
            tint = LidarTheme.colors.muted,
        )
    }
}

@Composable
private fun RailButton(panel: Panel, isOpen: Boolean, onClick: () -> Unit) {
    val colors = LidarTheme.colors
    val color = if (isOpen) colors.accent else colors.muted
    val interactions = remember { MutableInteractionSource() }
    Column(
        Modifier
            .fillMaxWidth()
            .buttonLook(interactions, if (isOpen) colors.soft else Color.Transparent)
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
            .semantics {
                selected = isOpen
                val toggle = {
                    onClick()
                    true
                }
                if (isOpen) collapse(action = toggle) else expand(action = toggle)
            }
            .height(56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(panel.icon, contentDescription = null, Modifier.size(20.dp), tint = color)
        Text(panel.title, color = color, style = LidarTheme.smallMedium)
    }
}
