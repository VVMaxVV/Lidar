package useCase.impl

import repository.CurrentPositionRepository
import repository.LidarDataRepository
import repository.ObstaclesRepository
import repository.PathRepository
import service.LidarScanner
import useCase.ScanUseCase

internal class ScanUseCaseImpl(
    private val currentPositionRepository: CurrentPositionRepository,
    private val lidarDataRepository: LidarDataRepository,
    private val obstaclesRepository: ObstaclesRepository,
    private val pathRepository: PathRepository,
    private val lidarScanner: LidarScanner,
) : ScanUseCase {
    override suspend fun execute() {
        val position = currentPositionRepository.getCurrentPosition().value ?: return
        val configuration = lidarDataRepository.getConfiguration().value ?: return
        val result = lidarScanner.scan(position, configuration) {
            obstaclesRepository.getLinesWithinPoints(it.firstPoint, it.secondPoint)
        }
        pathRepository.addObstacle(result.hits)
        lidarDataRepository.setScanResult(result)
    }
}
