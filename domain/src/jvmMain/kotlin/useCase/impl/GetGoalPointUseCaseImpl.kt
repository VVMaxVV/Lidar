package useCase.impl
import kotlinx.coroutines.flow.StateFlow

import model.Point
import repository.GoalPointRepository
import useCase.GetGoalPointUseCase

internal class GetGoalPointUseCaseImpl(private val goalPointRepository: GoalPointRepository) : GetGoalPointUseCase {
    override fun execute(): StateFlow<Point?> = goalPointRepository.getGoalPoint()
}
