package useCase
import kotlinx.coroutines.flow.StateFlow

import model.Position

interface GetCurrentPositionUseCase {
    fun execute(): StateFlow<Position?>
}
