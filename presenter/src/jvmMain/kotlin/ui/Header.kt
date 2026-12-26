package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ui.theme.LidarIcons
import ui.theme.LidarTheme

/** Chooses what the middle of the window shows, and hides the rail with its panel. */
@Composable
internal fun Header(layout: WindowLayout) {
    Row(
        Modifier
            .testTag("header")
            .fillMaxWidth()
            .edgeLine(Edge.BOTTOM, LidarTheme.colors.line)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ViewButtons(layout)
        MenuButton(layout)
    }
}

@Composable
private fun ViewButtons(layout: WindowLayout) {
    Row(
        Modifier
            .semantics {
                contentDescription = "View"
                isTraversalGroup = true
            }
            .background(LidarTheme.colors.background, RoundedCornerShape(11.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        ViewMode.entries.forEach { mode ->
            ViewButton(mode.title, isSelected = layout.view == mode) { layout.view = mode }
        }
    }
}

@Composable
private fun ViewButton(text: String, isSelected: Boolean, onSelect: () -> Unit) {
    val colors = LidarTheme.colors
    val interactions = remember { MutableInteractionSource() }
    Box(
        Modifier
            .buttonLook(
                interactions,
                if (isSelected) colors.surface else Color.Transparent,
                shape = LidarTheme.smallShape,
            )
            .toggleable(isSelected, interactions, indication = null, role = Role.Button) { onSelect() }
            .height(38.dp)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (isSelected) colors.ink else colors.muted, style = LidarTheme.medium)
    }
}

@Composable
private fun MenuButton(layout: WindowLayout) {
    val color = LidarTheme.colors.muted
    val interactions = remember { MutableInteractionSource() }
    Row(
        Modifier
            .buttonLook(interactions, Color.Transparent)
            .clickable(interactions, indication = null, role = Role.Button, onClick = layout::toggleMenu)
            .height(CONTROL_HEIGHT)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(LidarIcons.Menu, contentDescription = null, Modifier.size(18.dp), tint = color)
        Text(if (layout.isMenuShown) "Hide menu" else "Show menu", color = color, style = LidarTheme.medium)
    }
}
