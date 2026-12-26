package useCase.impl

import kotlinx.coroutines.flow.MutableStateFlow
import model.ExploredCells
import model.LidarConfiguration
import model.Line
import model.Location
import model.PathAlgorithm
import model.Point
import model.Position
import model.ScanResult
import repository.CurrentPositionRepository
import repository.GoalPointRepository
import repository.LidarDataRepository
import repository.ObstaclesRepository
import repository.PathRepository
import repository.PlannedPathRepository
import repository.TrajectoryRepository
import useCase.ScanUseCase

internal class FakePositions(start: Position?) : CurrentPositionRepository {
    val state = MutableStateFlow(start)
    override fun setCurrentPosition(position: Position) {
        state.value = position
    }
    override fun getCurrentPosition() = state
}

internal class FakeGoals(goal: Point?) : GoalPointRepository {
    val state = MutableStateFlow(goal)
    override fun setGoalPoint(goal: Point) {
        state.value = goal
    }
    override fun getGoalPoint() = state
    override fun clearGoalPoint() = Unit
}

internal class FakeTrajectory : TrajectoryRepository {
    val state = MutableStateFlow(emptyList<Point>())
    override fun addPoint(point: Point) {
        state.value += point
    }
    override fun getTrajectory() = state
    override fun clearTrajectory() = Unit
}

/** Remembers every path that was shown. */
internal class FakePlannedPath : PlannedPathRepository {
    val state = MutableStateFlow(emptyList<Point>())
    val shown = mutableListOf<List<Point>>()
    override fun setPath(path: List<Point>) {
        if (path != state.value) shown.add(path)
        state.value = path
    }
    override fun getPath() = state
    override fun clearPath() = setPath(emptyList())
}

internal class FakeLidar : LidarDataRepository {
    private val results = MutableStateFlow(ScanResult())
    override fun getConfiguration() = MutableStateFlow<LidarConfiguration?>(null)
    override fun setConfiguration(configuration: LidarConfiguration) = Unit
    override fun getScanResult() = results
    override fun setScanResult(result: ScanResult) {
        results.value = result
    }
}

/** Remembers only where the lidar has scanned. */
internal class FakeScan(private val positions: CurrentPositionRepository, private val lidar: LidarDataRepository) :
    ScanUseCase {
    val scans = mutableListOf<Position?>()
    override suspend fun execute() {
        scans.add(positions.getCurrentPosition().value)
        lidar.setScanResult(ScanResult(position = scans.last()))
    }
}

/** Real walls that nobody has seen. */
internal class FakeWalls(private val walls: List<Line> = emptyList()) : ObstaclesRepository {
    override fun getLinesWithinPoints(firstPoint: Point, secondPoint: Point) = walls
    override fun setLocation(location: Location) = Unit
}

/** A map where nothing is ever remembered. */
internal class EmptyMap : PathRepository {
    private var algorithm = PathAlgorithm.DEFAULT
    private var revision = 0
    override fun getAlgorithms() = PathAlgorithm.entries.toSet()
    override fun getAlgorithm() = algorithm
    override fun setAlgorithm(algorithm: PathAlgorithm) {
        this.algorithm = algorithm
        revision++
    }
    override fun getAlgorithmRevision() = revision
    override suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean) = listOf(goal)
    override fun getExploredCells() = MutableStateFlow<ExploredCells?>(null)
    override fun forgetSearch() = Unit
    override fun getStartPoint(start: Point, isReachable: (Point) -> Boolean) = start
    override fun isWayClear(from: Point, to: Point) = true
    override fun getClearance(from: Point, to: Point) = Double.POSITIVE_INFINITY
    override suspend fun addObstacle(list: List<Point>) = Unit
    override suspend fun clearMemorySpace() = Unit
}
