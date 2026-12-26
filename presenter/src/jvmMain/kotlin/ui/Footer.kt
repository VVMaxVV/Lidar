package ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import model.Point
import model.Position
import ui.theme.LidarTheme
import viewModel.Movement
import viewModel.PathAlgorithm
import kotlin.math.roundToInt

private const val NOTHING = "—"

/** Where the robot is, where it goes, and the button of the autopilot. */
@Composable
internal fun Footer(
    position: Position?,
    goal: Point?,
    plannedPath: List<Point>,
    algorithm: PathAlgorithm,
    movement: Movement,
    onToggleMove: () -> Unit,
) {
    val colors = LidarTheme.colors
    Row(
        Modifier
            .testTag("footer")
            .fillMaxWidth()
            .edgeLine(Edge.TOP, colors.line)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlowRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Whole numbers can be read while the robot moves
            Value("X", position?.currentCoordinates?.x?.roundToInt()?.toString() ?: NOTHING, 24.dp)
            Value("Y", position?.currentCoordinates?.y?.roundToInt()?.toString() ?: NOTHING, 24.dp)
            Value("Angle", position?.let(::angleText) ?: NOTHING, 36.dp)
            Value("Goal", goal?.let { "${it.x.roundToInt()}, ${it.y.roundToInt()}" } ?: "Not set", color = colors.goal)
            Value("Path", pathText(algorithm, position, plannedPath))
        }
        MoveButton(movement, onToggleMove)
    }
}

/** The angle is shown clockwise, the robot counts it counterclockwise. */
private fun angleText(position: Position) = "${(360 - position.currentTiltAngle.degrees.roundToInt()) % 360}°"

/** What is left of the way to the goal. It is known only while the autopilot drives. */
internal fun pathText(algorithm: PathAlgorithm, position: Position?, plannedPath: List<Point>): String =
    pathLength(position, plannedPath)?.let { "${algorithm.title}, $it m" } ?: NOTHING

/** Whole metres from the robot to the end of the path, or null if there is no path. */
internal fun pathLength(position: Position?, plannedPath: List<Point>): Int? {
    if (position == null || plannedPath.isEmpty()) return null
    val way = listOf(position.currentCoordinates) + plannedPath
    return way.zipWithNext(Point::getDistance).sum().roundToInt()
}

/** @param minWidth keeps the next values in place when this one gets one more digit */
@Composable
private fun Value(name: String, value: String, minWidth: Dp = 0.dp, color: Color = LidarTheme.colors.ink) {
    Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, color = LidarTheme.colors.muted)
        Text(value, Modifier.widthIn(min = minWidth), color = color, style = LidarTheme.medium)
    }
}

@Composable
private fun MoveButton(movement: Movement, onClick: () -> Unit) {
    val colors = LidarTheme.colors
    val isMoving = movement == Movement.MOVING
    TextButton(
        text = movement.buttonText,
        onClick = onClick,
        modifier = Modifier.widthIn(min = 148.dp),
        background = if (isMoving) colors.surface else colors.accent,
        border = if (isMoving) colors.ink else colors.accent,
        color = if (isMoving) colors.ink else colors.onAccent,
        style = LidarTheme.strong,
    )
}
