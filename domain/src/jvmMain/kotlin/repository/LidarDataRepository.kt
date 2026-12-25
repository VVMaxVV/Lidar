package repository

import kotlinx.coroutines.flow.StateFlow
import model.LidarConfiguration
import model.Point
import model.Ray
import model.sealedClass.DistanceToCollision

interface LidarDataRepository {
    fun getDistanceToObstaclesCollision(): StateFlow<List<DistanceToCollision>>

    fun getRays(): StateFlow<List<Ray>>

    suspend fun setupConfiguration(configuration: LidarConfiguration)
    fun getPointsInterception(): List<Point>
}
