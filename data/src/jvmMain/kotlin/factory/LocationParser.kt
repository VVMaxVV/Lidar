package factory

import model.Line
import model.Location
import model.Point
import model.Position
import model.Robot
import model.TiltAngle
import util.COORDINATE_TOLERANCE
import util.getDistance
import kotlin.math.abs

/** Longer walls would take too much memory to index. */
private const val MAX_COORDINATE = 10_000.0

/** Lines with their numbers, without comments, blank lines and the byte order mark. */
internal fun meaningfulLines(text: String): List<Pair<Int, String>> = text.removePrefix("\uFEFF")
    .lines()
    .mapIndexed { index, line -> index + 1 to line.substringBefore('#').trim() }
    .filter { it.second.isNotEmpty() }

/**
 * Reads a location file. Every line is `key: value`, a `#` starts a comment:
 * ```
 * name: a room          # shown on the button, once
 * start: 0 0 90         # x, y and optionally the heading in degrees counterclockwise from the Y axis, once
 * wall: -10 20 10 20    # x and y of both ends, at least once
 * ```
 * The start must be at least [Robot.RADIUS] away from every wall.
 *
 * @param file name of the file, for the error messages
 * @throws IllegalArgumentException with the file and the line if the text is wrong
 */
internal fun parseLocation(file: String, text: String): Location {
    var name: String? = null
    var start: Position? = null
    var startLine = 0
    val walls = mutableListOf<Line>()
    meaningfulLines(text).forEach { (number, line) ->
        fun check(condition: Boolean, message: () -> String) = require(condition) { "$file:$number: ${message()}" }

        fun numbers(value: String) = value.split(' ', '\t').filter { it.isNotEmpty() }.map {
            val coordinate = it.toDoubleOrNull()
            check(coordinate != null && abs(coordinate) <= MAX_COORDINATE) { "wrong number '$it'" }
            coordinate!!
        }

        check(':' in line) { "expected 'key: value', but got '$line'" }
        val key = line.substringBefore(':').trim()
        val value = line.substringAfter(':').trim()
        when (key) {
            "name" -> {
                check(name == null) { "the name is set twice" }
                check(value.isNotEmpty()) { "the name is empty" }
                name = value
            }
            "start" -> {
                check(start == null) { "the start is set twice" }
                val values = numbers(value)
                check(values.size in 2..3) { "start needs x, y and optionally a heading, but got '$value'" }
                start = Position(Point(values[0], values[1]), TiltAngle.ofDegrees(values.getOrElse(2) { 0.0 }))
                startLine = number
            }
            "wall" -> {
                val values = numbers(value)
                check(values.size == 4) { "wall needs 4 numbers, but got ${values.size}" }
                val wall = Line(Point(values[0], values[1]), Point(values[2], values[3]))
                check(wall.startPoint != wall.endPoint) { "the wall has no length" }
                walls.add(wall)
            }
            else -> check(false) { "unknown key '$key'" }
        }
    }
    val location = Location(
        name = requireNotNull(name) { "$file: the name is missing" },
        walls = walls.also { require(it.isNotEmpty()) { "$file: there are no walls" } },
        start = requireNotNull(start) { "$file: the start is missing" },
    )
    // Checked at the end, because walls can come after the start
    val gap = walls.minOf { getDistance(location.start.currentCoordinates, it) }
    require(gap >= Robot.RADIUS - COORDINATE_TOLERANCE) { "$file:$startLine: the start is too close to a wall" }
    return location
}
