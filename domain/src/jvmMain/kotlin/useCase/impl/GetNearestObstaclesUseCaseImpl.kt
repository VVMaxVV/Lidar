package useCase.impl

import model.Line
import model.Point
import repository.ObstaclesRepository
import useCase.GetNearestObstaclesUseCase

internal class GetNearestObstaclesUseCaseImpl(private val obstaclesRepository: ObstaclesRepository) :
    GetNearestObstaclesUseCase {
    override fun execute(point: Point, checkZone: Double): List<Line> = obstaclesRepository.getLinesWithinPoints(
        point.movedBy(checkZone, checkZone),
        point.movedBy(-checkZone, -checkZone),
    )
}
