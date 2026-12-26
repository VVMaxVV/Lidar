package ui

import model.Line
import model.Location
import model.Point
import model.Position
import model.TiltAngle

/** A square room around (0, 0), its walls are [halfSize] away from there. */
internal fun room(halfSize: Int) = room(-halfSize..halfSize)

/** A square room with its walls at the ends of the [range] along both axes. */
internal fun room(range: IntRange): Location {
    val (from, to) = range.first to range.last
    val corners = listOf(Point(from, from), Point(from, to), Point(to, to), Point(to, from))
    val walls = corners.indices.map { Line(corners[it], corners[(it + 1) % corners.size]) }
    return Location("room", walls, Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
}
