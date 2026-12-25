package useCase.impl

import kotlinx.coroutines.flow.StateFlow
import model.Ray
import repository.LidarDataRepository
import useCase.GetRaysOnPlaneUseCase

internal class GetRaysOnPlaneUseCaseImpl(private val lidarDataRepository: LidarDataRepository) : GetRaysOnPlaneUseCase {
    override fun execute(): StateFlow<List<Ray>> = lidarDataRepository.getRays()
}
