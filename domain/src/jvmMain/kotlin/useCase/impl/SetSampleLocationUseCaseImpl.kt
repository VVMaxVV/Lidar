package useCase.impl

import model.Location
import repository.ObstaclesRepository
import repository.PathRepository
import useCase.SetSampleLocationUseCase

internal class SetSampleLocationUseCaseImpl(
    private val obstaclesRepository: ObstaclesRepository,
    private val pathRepository: PathRepository,
) : SetSampleLocationUseCase {
    override suspend fun execute(location: Location) {
        obstaclesRepository.setLocation(location)
        pathRepository.clearMemorySpace()
    }
}
