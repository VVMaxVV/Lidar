package useCase.impl

import model.LidarConfiguration
import repository.LidarDataRepository
import useCase.SetupLidarConfigurationUseCase

internal class SetupLidarConfigurationUseCaseImpl(private val lidarDataRepository: LidarDataRepository) :
    SetupLidarConfigurationUseCase {
    override suspend fun execute(configuration: LidarConfiguration) {
        lidarDataRepository.setupConfiguration(configuration)
    }
}
