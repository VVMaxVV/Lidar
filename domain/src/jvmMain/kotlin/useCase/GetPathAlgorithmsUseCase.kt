package useCase

import model.PathAlgorithm

interface GetPathAlgorithmsUseCase {
    /** The algorithms that can be selected. */
    fun execute(): Set<PathAlgorithm>
}
