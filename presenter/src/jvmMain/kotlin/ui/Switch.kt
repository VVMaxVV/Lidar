package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ui.theme.LidarTheme

/** A switch of the design. The whole row with its [text] can be clicked. */
@Composable
internal fun Switch(text: String, isOn: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LidarTheme.colors
    val interactions = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .buttonLook(interactions, Color.Transparent)
            .toggleable(isOn, interactions, indication = null, role = Role.Switch, onValueChange = onChange)
            .height(CONTROL_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f))
        Box(
            Modifier.size(
                40.dp,
                24.dp,
            ).background(if (isOn) colors.accent else colors.muted, CircleShape).padding(3.dp),
            contentAlignment = if (isOn) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(Modifier.size(18.dp).background(colors.surface, CircleShape))
        }
    }
}
