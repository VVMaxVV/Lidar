package ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import model.LidarConfiguration
import model.Line
import model.Point
import model.Ray

/** The sensor picture with its caption. A click on it takes the focus from a text field. */
@Composable
internal fun SensorSection(
    view: LidarConfiguration?,
    seen: List<Point>,
    rays: List<Ray>,
    detections: List<Line>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.pointerInput(onClick) { detectTapGestures { onClick() } }) {
        SensorCanvas(
            view,
            seen,
            rays,
            detections,
            Modifier.fillMaxSize().testTag("sensor").semantics {
                role = Role.Image
                contentDescription = "What the lidar sees ahead of the robot"
            },
        )
        SectionCaption(
            "Sensor",
            view?.let { "${shortNumber(it.horizontalFov)}° · ${shortNumber(it.maxRange)} m" }.orEmpty(),
        )
    }
}
