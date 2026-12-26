package useCase

import model.PathAlgorithm

interface SetPathAlgorithmUseCase {
    /** The autopilot uses [algorithm] from now on. During a drive it plans again without a stop. */
    fun execute(algorithm: PathAlgorithm)
}
