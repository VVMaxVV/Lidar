package useCase.impl

import model.LidarConfiguration
import repository.LidarDataRepository
import useCase.ScanUseCase
import useCase.SetupLidarConfigurationUseCase

internal class SetupLidarConfigurationUseCaseImpl(
    private val lidarDataRepository: LidarDataRepository,
    private val scanUseCase: ScanUseCase,
) : SetupLidarConfigurationUseCase {
    override suspend fun execute(configuration: LidarConfiguration) {
        lidarDataRepository.setConfiguration(configuration)
        scanUseCase.execute()
    }
}
