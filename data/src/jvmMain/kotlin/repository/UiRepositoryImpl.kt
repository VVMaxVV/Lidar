package repository

import factory.RaysFactory
import model.LidarConfiguration
import model.Ray

internal class UiRepositoryImpl(private val raysFactory: RaysFactory) : UiRepository {
    // The displayed rays are the borders of the sectors.
    override fun getLidarUiRays(configuration: LidarConfiguration): List<Ray> =
        raysFactory.get(configuration.sectors + 1, configuration.horizontalFov, configuration.maxRange)
}
