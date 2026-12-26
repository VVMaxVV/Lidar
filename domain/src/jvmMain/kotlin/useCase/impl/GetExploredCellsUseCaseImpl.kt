package useCase.impl

import kotlinx.coroutines.flow.StateFlow
import model.ExploredCells
import repository.PathRepository
import useCase.GetExploredCellsUseCase

internal class GetExploredCellsUseCaseImpl(private val pathRepository: PathRepository) : GetExploredCellsUseCase {
    override fun execute(): StateFlow<ExploredCells?> = pathRepository.getExploredCells()
}
