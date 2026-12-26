package useCase

import di.dataModule
import di.domainModule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import model.ExploredCells
import model.LidarConfiguration
import model.Line
import model.Location
import model.PathAlgorithm
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import repository.CurrentPositionRepository
import repository.GoalPointRepository
import repository.PathRepository
import repository.PlannedPathRepository
import repository.TrajectoryRepository

/** A location switch with the real repositories, only the known obstacles are recorded. */
internal class SetSampleLocationTest {
    private val known = mutableListOf<Point>()
    private val paths = object : PathRepository {
        override fun getAlgorithms() = setOf(PathAlgorithm.DEFAULT)
        override fun getAlgorithm() = PathAlgorithm.DEFAULT
        override fun setAlgorithm(algorithm: PathAlgorithm) = Unit
        override fun getAlgorithmRevision() = 0
        override suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean) = emptyList<Point>()
        override fun getExploredCells() = MutableStateFlow<ExploredCells?>(null)
        override fun forgetSearch() = Unit
        override fun getStartPoint(start: Point, isReachable: (Point) -> Boolean) = start
        override fun isWayClear(from: Point, to: Point) = true
        override fun getClearance(from: Point, to: Point) = Double.POSITIVE_INFINITY
        override suspend fun addObstacle(list: List<Point>) {
            known.addAll(list)
        }
        override suspend fun clearMemorySpace() = known.clear()
    }
    private val koin =
        koinApplication { modules(dataModule(), domainModule(), module { single<PathRepository> { paths } }) }.koin

    @Test
    fun `GIVEN a driven robot WHEN the location is switched THEN only the new one is known`() = runBlocking {
        koin.get<SetupLidarConfigurationUseCase>().execute(LidarConfiguration(8, 48.0, 50.0))
        koin.get<SetCurrentPositionUseCase>().execute(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
        koin.get<SetGoalPointUseCase>().execute(Point(0, 5))
        koin.get<TrajectoryRepository>().addPoint(Point(0, 4))
        koin.get<PlannedPathRepository>().setPath(listOf(Point(0, 5)))
        val start = Position(Point(100, 100), TiltAngle.ofDegrees(180.0))
        val wall = Line(Point(80, 90), Point(120, 90))

        koin.get<SetSampleLocationUseCase>().execute(Location("other", listOf(wall), start))

        assertNull(koin.get<GoalPointRepository>().getGoalPoint().value)
        assertTrue(koin.get<TrajectoryRepository>().getTrajectory().value.isEmpty())
        assertTrue(koin.get<PlannedPathRepository>().getPath().value.isEmpty())
        assertEquals(start, koin.get<CurrentPositionRepository>().getCurrentPosition().value)
        // Every ray of the new position hits the only wall, nothing else is known.
        assertEquals(8, known.size)
        assertTrue("$known", known.all { it.y in 89.9..90.1 })
        assertEquals(known, koin.get<GetScanResultUseCase>().execute().value.hits)
    }
}
