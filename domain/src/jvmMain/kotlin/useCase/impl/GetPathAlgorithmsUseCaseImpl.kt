package useCase.impl

import model.PathAlgorithm
import repository.PathRepository
import useCase.GetPathAlgorithmsUseCase

internal class GetPathAlgorithmsUseCaseImpl(private val pathRepository: PathRepository) : GetPathAlgorithmsUseCase {
    override fun execute(): Set<PathAlgorithm> = pathRepository.getAlgorithms()
}
