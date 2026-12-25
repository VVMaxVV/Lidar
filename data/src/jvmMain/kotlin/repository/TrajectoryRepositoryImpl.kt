package repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import model.Point

private const val MAX_TRAJECTORY_SIZE = 255

internal class TrajectoryRepositoryImpl : TrajectoryRepository {
    private val trajectory = MutableStateFlow<List<Point>>(emptyList())

    override fun addPoint(point: Point) {
        trajectory.update { (it + point).takeLast(MAX_TRAJECTORY_SIZE) }
    }

    override fun getTrajectory(): StateFlow<List<Point>> = trajectory

    override fun clearTrajectory() {
        trajectory.value = emptyList()
    }
}
