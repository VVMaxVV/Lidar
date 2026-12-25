package useCase.impl
import kotlinx.coroutines.flow.StateFlow

import model.Position
import repository.CurrentPositionRepository
import useCase.GetCurrentPositionUseCase

internal class GetCurrentPositionUseCaseImpl(
    private val positionRepository: CurrentPositionRepository
) : GetCurrentPositionUseCase {
    override fun execute(): StateFlow<Position?> = positionRepository.getCurrentPosition()
}
