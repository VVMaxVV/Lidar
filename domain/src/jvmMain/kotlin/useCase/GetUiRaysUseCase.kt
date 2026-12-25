package useCase

import model.LidarConfiguration
import model.Ray

interface GetUiRaysUseCase {
    fun execute(configuration: LidarConfiguration): List<Ray>
}
