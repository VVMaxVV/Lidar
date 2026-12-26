package useCase

import kotlinx.coroutines.flow.StateFlow
import model.Point

interface GetPlannedPathUseCase {
    fun execute(): StateFlow<List<Point>>
}
