package viewModel

import model.LidarConfiguration
import model.Line
import model.Location
import model.PathAlgorithm
import model.Point
import model.Position
import model.Ray

/** Everything the window shows except messages. The UI only reads it. */
internal data class SimulatorState(
    val position: Position? = null,
    val goal: Point? = null,
    val trajectory: List<Point> = emptyList(),
    /** Where the autopilot is going to drive from [position], empty while it does not drive. */
    val plannedPath: List<Point> = emptyList(),
    /** The whole location, the map shows all of it. */
    val location: Location? = null,
    /** Measuring rays up to the wall they hit, world coordinates. */
    val worldRays: List<Ray> = emptyList(),
    /** The outline of what the sensor sees within the visible range, sensor coordinates. */
    val seenArea: List<Point> = emptyList(),
    /** Borders of the sectors up to the end of the seen area, sensor coordinates. */
    val sensorRays: List<Ray> = emptyList(),
    /** Detected obstacle segments, sensor coordinates. */
    val detections: List<Line> = emptyList(),
    /** What the sensor view shows: the lidar configuration with the visible range. */
    val view: LidarConfiguration? = null,
    val isTrajectoryVisible: Boolean = true,
    /** Whether the map shows [plannedPath]. */
    val isPlannedPathVisible: Boolean = true,
    /** Whether the map shows what the path search has looked at. */
    val areExploredCellsVisible: Boolean = false,
    val algorithm: PathAlgorithm = PathAlgorithm.DEFAULT,
    val movement: Movement = Movement.STOPPED,
)

internal enum class Movement(val buttonText: String) {
    STOPPED("Go to goal"),
    MOVING("Stop"),
}

/** [id] makes two equal texts two different messages, so each one is shown. */
internal data class Message(val id: Long, val text: String)
