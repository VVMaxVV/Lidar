package useCase.impl

import exception.CurrentPositionNotDefinedException
import model.Point
import repository.CurrentPositionRepository
import service.CollisionDetector
import useCase.IsMovePossibleUseCase

internal class IsMovePossibleUseCaseImpl(
    private val currentPositionRepository: CurrentPositionRepository,
    private val collisionDetector: CollisionDetector,
) : IsMovePossibleUseCase {
    override suspend fun execute(destination: Point): Boolean {
        val position =
            currentPositionRepository.getCurrentPosition().value ?: throw CurrentPositionNotDefinedException()
        return collisionDetector.isWayFree(position.currentCoordinates, destination)
    }
}
