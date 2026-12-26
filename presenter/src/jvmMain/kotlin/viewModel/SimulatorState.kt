package viewModel

import model.LidarConfiguration
import model.Line
import model.Location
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
    /** Walls around the robot, world coordinates. */
    val walls: List<Line> = emptyList(),
    /** Measuring rays up to the wall they hit, world coordinates. */
    val worldRays: List<Ray> = emptyList(),
    /** Displayed rays, sensor coordinates. */
    val sensorRays: List<Ray> = emptyList(),
    /** Detected obstacle segments, sensor coordinates. */
    val detections: List<Line> = emptyList(),
    /** What the sensor view shows: the lidar configuration with the visible range. */
    val view: LidarConfiguration? = null,
    val isTrajectoryVisible: Boolean = true,
    val movement: Movement = Movement.STOPPED,
)

internal enum class Movement(val buttonText: String) {
    STOPPED("Start move"),
    MOVING("Stop move"),
}

/** [id] makes two equal texts two different messages, so each one is shown. */
internal data class Message(val id: Long, val text: String)
