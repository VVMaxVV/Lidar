package useCase

import model.LineByOffset

interface GetObstaclesAroundUseCase {
    suspend fun execute(zoneAround: Double): List<LineByOffset>
}
