package useCase.impl

import model.Line
import repository.CurrentPositionRepository
import repository.ObstaclesRepository
import useCase.GetObstaclesAroundUseCase

internal class GetObstaclesAroundUseCaseImpl(
    private val obstaclesRepository: ObstaclesRepository,
    private val currentPositionRepository: CurrentPositionRepository,
) : GetObstaclesAroundUseCase {
    override suspend fun execute(zoneAround: Double): List<Line> {
        val point = currentPositionRepository.getCurrentPosition().value?.currentCoordinates ?: return emptyList()
        return obstaclesRepository.getLinesWithinPoints(
            point.movedBy(-zoneAround, zoneAround),
            point.movedBy(zoneAround, -zoneAround),
        )
    }
}
