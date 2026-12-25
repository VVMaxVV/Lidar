package service

import model.AABBBox
import model.Line
import model.Point
import model.Robot
import repository.ObstaclesRepository
import util.getDistance
import util.getNearestPoint

/** Rounding errors of a distance. The robot can touch a wall and drive along it. */
private const val DISTANCE_TOLERANCE = 1e-9

/** Halvings of a blocked way: a robot that drives into a wall stops within 1/1000 of a step from it. */
private const val HALVINGS = 10

/** Where the robot gets, and the point of the wall that has stopped it there, or null if nothing was in the way. */
internal data class Stop(val point: Point, val contact: Point?)

/** Checks movements against the real walls, also the ones that the lidar has not seen. */
internal class CollisionDetector(private val obstaclesRepository: ObstaclesRepository) {
    /** Whether the robot can go straight from [start] to [end]. The whole way is checked, however long it is. */
    fun isWayFree(start: Point, end: Point) = getWallsOnWay(start, end).isEmpty()

    /** Goes straight from [start] to [end], but not further than the first wall. */
    fun follow(start: Point, end: Point): Stop {
        // A robot that only turns touches nothing new, even if it stands on a wall
        if (start == end) return Stop(end, contact = null)
        val walls = getWallsOnWay(start, end)
        if (walls.isEmpty()) return Stop(end, contact = null)

        fun at(share: Double) = start.movedBy((end.x - start.x) * share, (end.y - start.y) * share)
        var free = 0.0
        var blocked = 1.0
        repeat(HALVINGS) {
            val middle = (free + blocked) / 2
            if (walls.none { isHit(Line(start, at(middle)), it) }) free = middle else blocked = middle
        }
        val point = at(free)
        return Stop(point, walls.map { getNearestPoint(point, it) }.minBy { it.getDistance(point) })
    }

    private fun getWallsOnWay(start: Point, end: Point): List<Line> {
        val way = Line(start, end)
        val area = AABBBox.around(listOf(start, end)).widenedBy(Robot.RADIUS)
        return obstaclesRepository.getLinesWithinPoints(area.firstPoint, area.secondPoint).filter { isHit(way, it) }
    }

    private fun isHit(way: Line, wall: Line): Boolean {
        val before = getDistance(way.startPoint, wall)
        // A robot that stands on a wall may leave it to any side, but not drive along it
        if (before <= DISTANCE_TOLERANCE) return getDistance(way.endPoint, wall) <= DISTANCE_TOLERANCE
        // A robot that is already too close may move away, but never come closer
        return getDistance(way, wall) < minOf(before, Robot.RADIUS) - DISTANCE_TOLERANCE
    }
}
