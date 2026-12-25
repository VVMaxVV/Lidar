package repository

import kotlinx.coroutines.flow.StateFlow
import model.Point

interface GoalPointRepository {
    fun setGoalPoint(goal: Point)

    fun getGoalPoint(): StateFlow<Point?>

    fun clearGoalPoint()
}
