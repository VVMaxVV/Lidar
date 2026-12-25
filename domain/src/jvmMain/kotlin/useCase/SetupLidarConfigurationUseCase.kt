package useCase

import model.LidarConfiguration

interface SetupLidarConfigurationUseCase {
    suspend fun execute(configuration: LidarConfiguration)
}
