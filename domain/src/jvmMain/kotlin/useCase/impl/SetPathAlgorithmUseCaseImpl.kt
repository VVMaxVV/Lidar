package useCase.impl

import model.PathAlgorithm
import repository.PathRepository
import repository.PlannedPathRepository
import useCase.SetPathAlgorithmUseCase

internal class SetPathAlgorithmUseCaseImpl(
    private val pathRepository: PathRepository,
    private val plannedPathRepository: PlannedPathRepository,
) : SetPathAlgorithmUseCase {
    override fun execute(algorithm: PathAlgorithm) {
        if (algorithm == pathRepository.getAlgorithm()) return
        pathRepository.setAlgorithm(algorithm)
        // The path and the cells of the old algorithm must not look like those of the new one.
        plannedPathRepository.clearPath()
        pathRepository.forgetSearch()
    }
}
