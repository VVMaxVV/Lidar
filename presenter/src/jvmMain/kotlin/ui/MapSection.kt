package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import model.Point
import ui.theme.LidarTheme
import viewModel.SimulatorState

/** The map with its caption. A click on it sets the goal and gives it the keys. */
@Composable
internal fun MapSection(
    state: SimulatorState,
    exploredCells: List<Point>,
    onPickGoal: (Point) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactions = remember { MutableInteractionSource() }
    val focus = remember { FocusRequester() }
    val scales = rememberMapScales(state.location?.walls.orEmpty())
    Box(
        modifier
            .focusRing(interactions, RoundedCornerShape(0.dp), offset = (-3).dp)
            .focusRequester(focus)
            .focusable(interactionSource = interactions)
            .semantics { contentDescription = "Map. Drive with W A S D, turn with the left and right arrows" },
    ) {
        MapCanvas(
            state,
            Modifier
                .fillMaxSize()
                .testTag("map")
                .pointerHoverIcon(PointerIcon.Crosshair)
                .pointerInput(scales, onPickGoal) {
                    detectTapGestures {
                        onPickGoal(scales.at(size.toSize()).viewport.toWorld(it))
                        focus.requestFocus()
                    }
                }
                .semantics {
                    role = Role.Image
                    contentDescription = "Location from above with the robot, its trajectory and the goal"
                },
            exploredCells,
            scales,
        )
        SectionCaption("Map", state.location?.name.orEmpty())
    }
}

/** The name of a section in its corner with some [details]. */
@Composable
internal fun SectionCaption(name: String, details: String) {
    val colors = LidarTheme.colors
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(name) }
            withStyle(SpanStyle(color = colors.muted)) { append(" $details") }
        },
        Modifier
            .padding(start = 10.dp, top = 14.dp, end = 10.dp)
            .background(colors.surface, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
