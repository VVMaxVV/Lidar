package service

import model.AABBBox
import model.Line
import model.Point
import model.Robot
import repository.ObstaclesRepository
import util.getDistance

/** Rounding errors of a distance. The robot can touch a wall and drive along it. */
private const val DISTANCE_TOLERANCE = 1e-9

/** Checks movements against the real walls, also the ones that the lidar has not seen. */
internal class CollisionDetector(private val obstaclesRepository: ObstaclesRepository) {
    /** Whether the robot can go straight from [start] to [end]. The whole way is checked, however long it is. */
    fun isWayFree(start: Point, end: Point): Boolean {
        val way = Line(start, end)
        val area = AABBBox.around(listOf(start, end)).widenedBy(Robot.RADIUS)
        return obstaclesRepository.getLinesWithinPoints(area.firstPoint, area.secondPoint).none { isHit(way, it) }
    }

    private fun isHit(way: Line, wall: Line): Boolean {
        val before = getDistance(way.startPoint, wall)
        // A robot that stands on a wall may leave it to any side, but not drive along it
        if (before <= DISTANCE_TOLERANCE) return getDistance(way.endPoint, wall) <= DISTANCE_TOLERANCE
        // A robot that is already too close may move away, but never come closer
        return getDistance(way, wall) < minOf(before, Robot.RADIUS) - DISTANCE_TOLERANCE
    }
}
