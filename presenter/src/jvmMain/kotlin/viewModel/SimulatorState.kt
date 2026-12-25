package viewModel

import androidx.compose.ui.geometry.Offset
import model.LineByOffset
import model.Point
import model.Position
import model.Ray
import model.RayTracingConfiguration

/** Everything the window shows. The UI only reads it. */
internal data class SimulatorState(
    val position: Position? = null,
    val goal: Point? = null,
    val trajectory: List<Point> = emptyList(),
    /** Walls of the location, world coordinates. */
    val walls: List<LineByOffset> = emptyList(),
    /** Measuring rays, world coordinates. */
    val worldRays: List<Ray> = emptyList(),
    /** Displayed rays, sensor coordinates. */
    val sensorRays: List<Ray> = emptyList(),
    /** Detected obstacle segments, sensor coordinates. */
    val detections: List<Pair<Offset, Offset>> = emptyList(),
    val config: RayTracingConfiguration? = null,
    val visibleRange: Float? = null,
    val isTrajectoryVisible: Boolean = true,
    val movement: Movement = Movement.STOPPED,
    val message: Message? = null,
)

internal enum class Movement(val buttonText: String) {
    STOPPED("Start move"),
    MOVING("Stop move"),
    NOT_POSSIBLE("Move is not possible"),
}

/** [id] makes two equal texts two different messages, so each one is shown. */
internal data class Message(val id: Long, val text: String)
