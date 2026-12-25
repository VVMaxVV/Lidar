package useCase.impl

import factory.RaysFactory
import model.LidarConfiguration
import model.Ray
import useCase.GetUiRaysUseCase

internal class GetLidarUiRaysUseCaseImpl(private val raysFactory: RaysFactory) : GetUiRaysUseCase {
    // The displayed rays are the borders of the sectors.
    override fun execute(configuration: LidarConfiguration): List<Ray> =
        raysFactory.get(configuration.sectors + 1, configuration.horizontalFov, configuration.maxRange)
}
