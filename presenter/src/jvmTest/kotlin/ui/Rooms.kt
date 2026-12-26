package ui

import model.Line
import model.Location
import model.Point
import model.Position
import model.TiltAngle

/** A square room around (0, 0), its walls are [halfSize] away from there. */
internal fun room(halfSize: Int): Location {
    val corners = listOf(-1 to -1, -1 to 1, 1 to 1, 1 to -1).map { (x, y) -> Point(x * halfSize, y * halfSize) }
    val walls = corners.indices.map { Line(corners[it], corners[(it + 1) % corners.size]) }
    return Location("room", walls, Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
}
