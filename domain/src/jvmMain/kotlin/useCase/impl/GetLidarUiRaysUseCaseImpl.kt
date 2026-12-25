package useCase.impl

import model.LidarConfiguration
import model.Ray
import repository.UiRepository
import useCase.GetUiRaysUseCase

internal class GetLidarUiRaysUseCaseImpl(private val uiRepository: UiRepository) : GetUiRaysUseCase {
    override fun execute(configuration: LidarConfiguration): List<Ray> = uiRepository.getLidarUiRays(configuration)
}
