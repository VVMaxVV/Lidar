package repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import model.Point

/** At most two points per unit, so at least 1023 units: the longest tested drive takes about 570. */
private const val MAX_TRAJECTORY_SIZE = 2048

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
