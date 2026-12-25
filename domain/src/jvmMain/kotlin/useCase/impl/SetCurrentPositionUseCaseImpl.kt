package useCase.impl

import model.Position
import repository.CurrentPositionRepository
import useCase.ScanUseCase
import useCase.SetCurrentPositionUseCase

internal class SetCurrentPositionUseCaseImpl(
    private val currentPositionRepository: CurrentPositionRepository,
    private val scanUseCase: ScanUseCase,
) : SetCurrentPositionUseCase {
    override suspend fun execute(currentPosition: Position) {
        currentPositionRepository.setCurrentPosition(currentPosition)
        scanUseCase.execute()
    }
}
