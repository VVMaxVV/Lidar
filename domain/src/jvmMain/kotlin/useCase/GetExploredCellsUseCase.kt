package useCase

import kotlinx.coroutines.flow.StateFlow
import model.ExploredCells

interface GetExploredCellsUseCase {
    /** What the search of the present path has looked at, null while the autopilot does not drive. */
    fun execute(): StateFlow<ExploredCells?>
}
