package repository

import factory.ObstaclesFactory
import factory.PathFactory
import factory.RaysFactory
import kotlinx.coroutines.runBlocking
import mapper.OffsetMapper
import mapper.PointMapper
import model.Line
import model.Obstacle
import model.Point
import model.Position
import model.RayTracingConfiguration
import model.TiltAngle
import model.sealedClass.DistanceToCollision
import model.sealedClass.LocationSample
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.atan2

internal class LidarDataRepositoryImplTest {
    // A wall ahead that only the rays with a negative x can reach
    private val walls = object : ObstaclesRepository {
        override fun getAllObstacles() = emptyList<Obstacle>()
        override fun getLinesWithinPoints(firstPoint: Point, secondPoint: Point) =
            listOf(Line(Point(-30f, 10f), Point(-0.5f, 10f)))
        override fun setLocationSample(locationSample: LocationSample) = Unit
    }
    private val repository = LidarDataRepositoryImpl(
        walls,
        RaysFactory(),
        PointMapper(),
        OffsetMapper(),
        PathRepositoryImpl(PathFactory())
    )

    private fun measuredAngles(sectors: Int): List<Double> = runBlocking {
        repository.setupConfiguration(RayTracingConfiguration(sectors + 1, 48, 50))
        repository.setCurrentPosition(Position(Point(0f, 0f), TiltAngle(0)))
        repository.getRays().value.map { Math.toDegrees(atan2(it.end.y.toDouble(), it.end.x.toDouble())) - 90 }
    }

    @Test
    fun `GIVEN two sectors THEN the rays go through their centres`() {
        val angles = measuredAngles(sectors = 2)

        assertEquals(-12.0, angles[0], 0.01)
        assertEquals(12.0, angles[1], 0.01)
    }

    @Test
    fun `GIVEN one sector THEN one ray goes straight ahead`() {
        assertEquals(0.0, measuredAngles(sectors = 1).single(), 0.01)
    }

    @Test
    fun `GIVEN rays that miss WHEN scanning THEN each ray keeps its own place in the list`() = runBlocking {
        repository.setupConfiguration(RayTracingConfiguration(5, 48, 50))

        repository.setCurrentPosition(Position(Point(0f, 0f), TiltAngle(0)))

        val hits = repository.getDistanceToObstaclesCollision().value.map {
            it is DistanceToCollision.WithinMeasurement
        }
        assertEquals(listOf(false, false, true, true), hits)
    }

    @Test
    fun `GIVEN wide fov and rotated robot THEN a wall near the maximum range is seen`() = runBlocking {
        // The real first location: its top wall is at y = 20, 29 away from the robot
        val repository = LidarDataRepositoryImpl(
            ObstaclesRepositoryImpl(ObstaclesFactory()),
            RaysFactory(),
            PointMapper(),
            OffsetMapper(),
            PathRepositoryImpl(PathFactory())
        )
        repository.setupConfiguration(RayTracingConfiguration(33, 160, 30))

        repository.setCurrentPosition(Position(Point(0f, -9f), TiltAngle(40)))

        assertEquals(6, repository.getPointsInterception().count { it.y.toFloat() > 19.9f })
    }
}
