package useCase.impl

import model.Point
import model.Position
import repository.PathRepository
import service.CollisionDetector
import useCase.GetPathUseCase

/** Ways to try if there is no path from where the robot stands. */
private val ESCAPE_DISTANCES = listOf(0.3, 0.6, 0.9)
private const val ESCAPE_ANGLE = 30

internal class GetPathUseCaseImpl(
    private val pathRepository: PathRepository,
    private val collisionDetector: CollisionDetector,
) : GetPathUseCase {
    override suspend fun execute(start: Position, goal: Point): List<Point> {
        val tried = mutableSetOf<Point>()
        findPath(start, goal, tried).ifEmpty { null }?.let { return it }
        // Beside the end of a wall every cell can be out of reach, so the robot first makes room for itself.
        return ESCAPE_DISTANCES.asSequence()
            .flatMap { distance ->
                (0 until 360 step ESCAPE_ANGLE).map { start.currentCoordinates.atDistance(distance, it.toDouble()) }
            }
            .filter { collisionDetector.isWayFree(start.currentCoordinates, it) }
            .firstNotNullOfOrNull { escape ->
                findPath(start.movedTo(escape), goal, tried).ifEmpty { null }?.let { listOf(escape) + it }
            }
            .orEmpty()
    }

    /** @param tried where the searches have begun: another one from there would find nothing either */
    private suspend fun findPath(start: Position, goal: Point, tried: MutableSet<Point>): List<Point> {
        val from = start.currentCoordinates
        // The map does not tell on which side of a wall the robot is, so only this first way uses the real walls.
        val isReachable = { point: Point -> collisionDetector.isWayFree(from, point) }
        val first = pathRepository.getStartPoint(from, isReachable)
        if (first == null || !tried.add(first)) return emptyList()
        return smooth(from, pathRepository.getPath(start, goal, isReachable))
    }

    /** Leaves out every point that the robot can pass by on a clear straight way. */
    private fun smooth(from: Point, path: List<Point>): List<Point> {
        val result = mutableListOf<Point>()
        var point = from
        var next = 0
        while (next < path.size) {
            next = (path.lastIndex downTo next + 1).firstOrNull { pathRepository.isWayClear(point, path[it]) } ?: next
            point = path[next++]
            result.add(point)
        }
        return result
    }
}
