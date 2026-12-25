package useCase.impl

import model.Point
import model.Position
import repository.PathRepository
import service.CollisionDetector
import useCase.GetPathUseCase

internal class GetPathUseCaseImpl(
    private val pathRepository: PathRepository,
    private val collisionDetector: CollisionDetector,
) : GetPathUseCase {
    // The map does not tell on which side of a wall the robot is, so only this first way uses the real walls.
    override suspend fun execute(start: Position, goal: Point) =
        pathRepository.getPath(start, goal) { collisionDetector.isWayFree(start.currentCoordinates, it) }
}
