package useCase.impl

import factory.RaysFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import model.LidarConfiguration
import model.Line
import model.Location
import model.Point
import model.Position
import model.ScanResult
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Test
import repository.CurrentPositionRepository
import repository.LidarDataRepository
import repository.ObstaclesRepository
import repository.PathRepository
import service.LidarScanner

internal class SetCurrentPositionUseCaseTest {
    private val positions = object : CurrentPositionRepository {
        val state = MutableStateFlow<Position?>(null)
        override fun setCurrentPosition(position: Position) {
            state.value = position
        }
        override fun getCurrentPosition() = state
    }
    private val results = mutableListOf<ScanResult>()
    private val lidar = object : LidarDataRepository {
        val current = MutableStateFlow<LidarConfiguration?>(null)
        override fun getConfiguration() = current
        override fun setConfiguration(configuration: LidarConfiguration) {
            current.value = configuration
        }
        override fun getScanResult() = MutableStateFlow(results.last())
        override fun setScanResult(result: ScanResult) {
            results.add(result)
        }
    }
    private val walls = object : ObstaclesRepository {
        override fun getLinesWithinPoints(firstPoint: Point, secondPoint: Point) =
            listOf(Line(Point(-5, 10), Point(5, 10)))
        override fun setLocation(location: Location) = Unit
    }
    private val detections = mutableListOf<Point>()
    private val paths = object : PathRepository {
        override suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean) = emptyList<Point>()
        override fun isWayClear(from: Point, to: Point) = true
        override fun getClearance(from: Point, to: Point) = Double.POSITIVE_INFINITY
        override suspend fun addObstacle(list: List<Point>) {
            detections.addAll(list)
        }
        override suspend fun clearMemorySpace() = detections.clear()
    }
    private val scan = ScanUseCaseImpl(positions, lidar, walls, paths, LidarScanner(RaysFactory()))
    private val setPosition = SetCurrentPositionUseCaseImpl(positions, scan)
    private val setConfiguration = SetupLidarConfigurationUseCaseImpl(lidar, scan)

    private val start = Position(Point(0, 0), TiltAngle.ofDegrees(0.0))

    @Test
    fun `GIVEN new position THEN the lidar scans once and the detections are remembered`() = runBlocking {
        setConfiguration.execute(LidarConfiguration(1, 48.0, 50.0))

        setPosition.execute(start)

        assertEquals(start, positions.state.value)
        assertEquals(1, results.size)
        assertEquals(results.single().hits, detections)
        assertEquals(1, detections.size)

        setPosition.execute(start.rotatedBy(5.0))

        assertEquals(2, results.size)
    }

    @Test
    fun `GIVEN position without configuration THEN the first scan runs when the configuration comes`() = runBlocking {
        setPosition.execute(start)
        assertEquals(0, results.size)

        setConfiguration.execute(LidarConfiguration(1, 48.0, 50.0))

        assertEquals(1, results.size)
    }
}
