package repository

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

    @Test
    fun `GIVEN rays that miss WHEN scanning THEN each ray keeps its own place in the list`() = runBlocking {
        repository.setupConfiguration(RayTracingConfiguration(5, 48, 50))

        repository.setCurrentPosition(Position(Point(0f, 0f), TiltAngle(0)))

        val hits = repository.getDistanceToObstaclesCollision().value.map {
            it is DistanceToCollision.WithinMeasurement
        }
        assertEquals(listOf(false, false, true, true), hits)
    }
}
