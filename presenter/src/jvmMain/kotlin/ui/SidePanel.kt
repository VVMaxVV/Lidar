package ui

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.theme.LidarIcons
import ui.theme.LidarTheme

internal val PANEL_WIDTH = 280.dp
internal val PANEL_PADDING = 20.dp

/** The panel next to the rail. Its [content] scrolls together with the title if the window is low. */
@Composable
internal fun SidePanel(title: String, onHide: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    Box(
        Modifier
            .testTag("panel")
            .semantics { isTraversalGroup = true }
            .width(PANEL_WIDTH)
            .fillMaxHeight()
            .edgeLine(Edge.END, LidarTheme.colors.line),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(scroll).padding(PANEL_PADDING),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Row(Modifier.fillMaxWidth().height(28.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f).semantics { heading() }, style = LidarTheme.title)
                HidePanelButton(onHide)
            }
            content()
        }
        // Shown only if there is something to scroll
        VerticalScrollbar(rememberScrollbarAdapter(scroll), Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

@Composable
private fun HidePanelButton(onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    Box(
        Modifier
            // As easy to hit as the other buttons, and still its icon ends where the panel content does
            .offset(x = 12.dp)
            .requiredSize(CONTROL_HEIGHT)
            .buttonLook(interactions, Color.Transparent)
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(LidarIcons.HidePanel, "Hide panel", Modifier.size(18.dp), tint = LidarTheme.colors.muted)
    }
}

/** A titled group of controls inside a panel, with a [gap] between them. */
@Composable
internal fun PanelSection(title: String, gap: Dp = 12.dp, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
        Text(title, Modifier.semantics { heading() }, style = LidarTheme.strong)
        content()
    }

@Composable
internal fun Hint(text: String) = Text(text, color = LidarTheme.colors.muted, style = LidarTheme.hint)
