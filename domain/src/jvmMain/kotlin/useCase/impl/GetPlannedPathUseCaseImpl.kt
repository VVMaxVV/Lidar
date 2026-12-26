package useCase.impl

import kotlinx.coroutines.flow.StateFlow
import model.Point
import repository.PlannedPathRepository
import useCase.GetPlannedPathUseCase

internal class GetPlannedPathUseCaseImpl(private val plannedPathRepository: PlannedPathRepository) :
    GetPlannedPathUseCase {
    override fun execute(): StateFlow<List<Point>> = plannedPathRepository.getPath()
}
