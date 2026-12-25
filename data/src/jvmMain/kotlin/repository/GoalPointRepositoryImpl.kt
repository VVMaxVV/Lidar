package repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import model.Point

internal class GoalPointRepositoryImpl : GoalPointRepository {
    private val goalPoint = MutableStateFlow<Point?>(null)

    override fun setGoalPoint(goal: Point) {
        goalPoint.value = goal
    }

    override fun getGoalPoint(): StateFlow<Point?> = goalPoint

    override fun clearGoalPoint() {
        goalPoint.value = null
    }
}
