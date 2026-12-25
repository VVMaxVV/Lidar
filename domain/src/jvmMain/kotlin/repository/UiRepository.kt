package repository

import model.LidarConfiguration
import model.Ray

interface UiRepository {
    fun getLidarUiRays(configuration: LidarConfiguration): List<Ray>
}
