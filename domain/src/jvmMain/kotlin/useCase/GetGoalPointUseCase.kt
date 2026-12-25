package useCase
import kotlinx.coroutines.flow.StateFlow

import model.Point

interface GetGoalPointUseCase {
    fun execute(): StateFlow<Point?>
}
