package useCase

import model.Line

interface GetObstaclesAroundUseCase {
    suspend fun execute(zoneAround: Double): List<Line>
}
