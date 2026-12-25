package useCase.impl

import androidx.compose.ui.geometry.Offset
import model.LineByOffset
import repository.CurrentPositionRepository
import repository.ObstaclesRepository
import useCase.GetObstaclesAroundUseCase

internal class GetObstaclesAroundUseCaseImpl(
    private val obstaclesRepository: ObstaclesRepository,
    private val currentPositionRepository: CurrentPositionRepository,
) : GetObstaclesAroundUseCase {
    override suspend fun execute(zoneAround: Double): List<LineByOffset> {
        return currentPositionRepository.getCurrentPosition().value?.currentCoordinates?.let { point ->
            return@let obstaclesRepository.getLinesWithinPoints(
                point.movedBy(-zoneAround, zoneAround),
                point.movedBy(zoneAround, -zoneAround),
            ).map {
                LineByOffset(
                    Offset(it.startPoint.x.toFloat(), (it.startPoint.y.toFloat())),
                    Offset(it.endPoint.x.toFloat(), (it.endPoint.y.toFloat())),
                )
            }
        } ?: emptyList()
    }
}
