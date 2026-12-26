package di

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import model.ExploredCells
import model.LidarConfiguration
import model.PathAlgorithm
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.Koin
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import repository.CurrentPositionRepository
import repository.GoalPointRepository
import repository.LidarDataRepository
import repository.PathRepository
import useCase.GetScanResultUseCase
import useCase.SetCurrentPositionUseCase
import useCase.SetGoalPointUseCase
import useCase.SetupLidarConfigurationUseCase

internal class DataModuleTest {
    private class FakePathRepository : PathRepository {
        val obstacles = mutableListOf<Point>()
        override fun getAlgorithms() = setOf(PathAlgorithm.DEFAULT)
        override fun getAlgorithm() = PathAlgorithm.DEFAULT
        override fun setAlgorithm(algorithm: PathAlgorithm) = Unit
        override fun getAlgorithmRevision() = 0
        override suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean) =
            listOf(start.currentCoordinates, goal)
        override fun getExploredCells() = MutableStateFlow<ExploredCells?>(null)
        override fun forgetSearch() = Unit
        override fun getStartPoint(start: Point, isReachable: (Point) -> Boolean) = start
        override fun isWayClear(from: Point, to: Point) = true
        override fun getClearance(from: Point, to: Point) = Double.POSITIVE_INFINITY
        override suspend fun addObstacle(list: List<Point>) {
            obstacles.addAll(list)
        }
        override suspend fun clearMemorySpace() = obstacles.clear()
    }

    private fun koin(vararg overrides: Module) =
        koinApplication { modules(listOf(dataModule(), domainModule()) + overrides) }.koin

    private suspend fun Koin.scan() {
        get<SetupLidarConfigurationUseCase>().execute(LidarConfiguration(4, 48.0, 50.0))
        get<SetCurrentPositionUseCase>().execute(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
    }

    @Test
    fun `GIVEN fake path repository THEN the others work and the detections go to the fake`() = runBlocking {
        val fake = FakePathRepository()
        val koin = koin(module { single<PathRepository> { fake } })

        koin.get<SetGoalPointUseCase>().execute(Point(1, 2))
        koin.scan()

        assertEquals(Point(1, 2), koin.get<GoalPointRepository>().getGoalPoint().value)
        assertEquals(4, fake.obstacles.size)
        assertEquals(koin.get<GetScanResultUseCase>().execute().value.hits, fake.obstacles)
    }

    @Test
    fun `GIVEN two containers THEN they do not share state`() = runBlocking {
        val used = koin()
        val fresh = koin()

        used.get<SetGoalPointUseCase>().execute(Point(1, 2))
        used.scan()

        assertNotSame(used.get<PathRepository>(), fresh.get<PathRepository>())
        assertNotNull(used.get<CurrentPositionRepository>().getCurrentPosition().value)
        assertNull(fresh.get<CurrentPositionRepository>().getCurrentPosition().value)
        assertNull(fresh.get<GoalPointRepository>().getGoalPoint().value)
        assertTrue(fresh.get<LidarDataRepository>().getScanResult().value.measurements.isEmpty())
    }
}
