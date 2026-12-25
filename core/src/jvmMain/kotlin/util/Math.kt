package util

import model.Line
import model.Point
import model.Ray
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** How far past its end a line still counts as touched, as a part of its length. */
private const val END_TOLERANCE = 1e-9

/** Sine of the angle between two lines that are still parallel. Turned rays have such errors. */
private const val PARALLEL_TOLERANCE = 1e-12

/** How far from the line of a way a parallel wall may be and still lie on it. */
private const val SAME_LINE_TOLERANCE = 1e-9

fun Double.toRadians() = this * PI / 180

fun getX(distance: Double, angle: Double, currentPositionX: Double = 0.0) =
    cos(angle.toRadians()) * distance + currentPositionX

fun getY(distance: Double, angle: Double, currentPositionY: Double = 0.0) =
    sin(angle.toRadians()) * distance + currentPositionY

fun getPointIntersectionOfLines(ray: Ray, line: Line): Point? =
    getIntersection(ray.start, ray.end, line.startPoint, line.endPoint)

fun getPointIntersectionOfLines(firstLine: Line, secondLine: Line): Point? =
    getIntersection(firstLine.startPoint, firstLine.endPoint, secondLine.startPoint, secondLine.endPoint)

fun isLineIntersection(firstLine: Line, secondLine: Line) = getPointIntersectionOfLines(firstLine, secondLine) != null

/** The point of [line] nearest to [point]. */
fun getNearestPoint(point: Point, line: Line): Point {
    val dx = line.endPoint.x - line.startPoint.x
    val dy = line.endPoint.y - line.startPoint.y
    val lengthSquared = dx * dx + dy * dy
    if (lengthSquared == 0.0) return line.startPoint

    val along = ((point.x - line.startPoint.x) * dx + (point.y - line.startPoint.y) * dy) / lengthSquared
    val nearest = along.coerceIn(0.0, 1.0)
    return line.startPoint.movedBy(nearest * dx, nearest * dy)
}

/** The shortest distance from [point] to any point of [line]. */
fun getDistance(point: Point, line: Line) = point.getDistance(getNearestPoint(point, line))

/** The shortest distance between two lines, zero if they meet. */
fun getDistance(firstLine: Line, secondLine: Line): Double {
    if (isLineIntersection(firstLine, secondLine)) return 0.0
    // Lines that do not meet are nearest at one of the four ends
    return minOf(
        getDistance(firstLine.startPoint, secondLine),
        getDistance(firstLine.endPoint, secondLine),
        getDistance(secondLine.startPoint, firstLine),
        getDistance(secondLine.endPoint, firstLine),
    )
}

/** Where the way from [start] to [end] first meets the wall, or null. A way along the wall meets it too. */
private fun getIntersection(start: Point, end: Point, wallStart: Point, wallEnd: Point): Point? {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val wallDx = wallEnd.x - wallStart.x
    val wallDy = wallEnd.y - wallStart.y
    val denominator = dx * wallDy - dy * wallDx
    val length = hypot(dx, dy)
    val wallLength = hypot(wallDx, wallDy)
    if (length == 0.0 || wallLength == 0.0) return null

    val toWallX = wallStart.x - start.x
    val toWallY = wallStart.y - start.y
    if (abs(denominator) <= PARALLEL_TOLERANCE * length * wallLength) {
        if (abs(toWallX * dy - toWallY * dx) > SAME_LINE_TOLERANCE * length) return null
        // Both are on one line. The nearest common point is where the wall begins, seen from the start.
        val first = (toWallX * dx + toWallY * dy) / (length * length)
        val second = first + (wallDx * dx + wallDy * dy) / (length * length)
        val nearest = maxOf(minOf(first, second), 0.0)
        if (maxOf(first, second) < 0.0 || nearest > 1 + END_TOLERANCE) return null
        return Point(start.x + nearest * dx, start.y + nearest * dy)
    }

    val t = (toWallX * wallDy - toWallY * wallDx) / denominator
    val u = (toWallX * dy - toWallY * dx) / denominator
    // No tolerance at the start, so that a robot next to a wall can always drive away from it.
    if (t !in 0.0..1 + END_TOLERANCE || u !in -END_TOLERANCE..1 + END_TOLERANCE) return null
    return Point(start.x + t * dx, start.y + t * dy)
}
