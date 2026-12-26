package useCase

import di.dataModule
import di.domainModule
import factory.PathFactories
import factory.PathPlannerFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import model.LidarConfiguration
import model.Line
import model.Motion
import model.PathAlgorithm
import model.Point
import model.Position
import model.Robot
import model.ScanResult
import model.TiltAngle
import org.junit.Assert.assertTrue
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import repository.CurrentPositionRepository
import repository.CurrentPositionRepositoryImpl
import repository.LidarDataRepository
import repository.LidarDataRepositoryImpl
import repository.PathRepository
import repository.PathRepositoryImpl
import repository.PlannedPathRepository
import repository.PlannedPathRepositoryImpl
import util.getDistance
import util.isLineIntersection
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlin.time.TimeSource

internal const val FIRST = 0
internal const val SECOND = 1
internal const val THIRD = 2
internal const val FOURTH = 3

internal val defaultLidar = LidarConfiguration(16, 48.0, 50.0)

/**
 * The real modules in virtual time. Remembers every position and scan of the robot.
 *
 * @param algorithm the one that is selected from the beginning
 * @param factories replace the real path algorithms
 */
internal class Simulator(
    algorithm: PathAlgorithm = PathAlgorithm.DEFAULT,
    factories: Map<PathAlgorithm, PathPlannerFactory>? = null,
) {
    class Moment(val time: Duration, val position: Position) {
        val point get() = position.currentCoordinates
    }

    /** What happened between two positions. */
    class Step(val from: Moment, val to: Moment) {
        val way = Line(from.point, to.point)
        val seconds = (to.time - from.time).toDouble(DurationUnit.SECONDS)
        val distance = from.point.getDistance(to.point)
        val turn = abs(from.position.currentTiltAngle.turnTo(to.position.currentTiltAngle))
        val speed get() = distance / seconds
    }

    private val scheduler = TestCoroutineScheduler()
    private val begin = scheduler.timeSource.markNow()
    private val track = mutableListOf<Moment>()

    /** Every step since the start. */
    val steps get() = track.zipWithNext(::Step)

    /** Where the lidar has scanned since the start. */
    val scans = mutableListOf<Position?>()

    /** Every change of the planned path. */
    val plannedPaths = mutableListOf<List<Point>>()
    val plannedPath get() = koin.get<GetPlannedPathUseCase>().execute().value
    var searches = 0
        private set
    var walls = emptyList<Line>()
        private set

    val koin = koinApplication {
        modules(
            dataModule(),
            domainModule(),
            module {
                single<TimeSource> { scheduler.timeSource }
                single<CoroutineDispatcher> { StandardTestDispatcher(scheduler) }
                single<CurrentPositionRepository> { RecordingPositions() }
                single<LidarDataRepository> { RecordingScans() }
                single<PlannedPathRepository> { RecordingPlans() }
                if (factories != null) single { PathFactories(factories) }
                single<PathRepository> { CountingPaths(PathRepositoryImpl(get(), get())) }
            },
        )
    }.koin

    init {
        koin.get<SetPathAlgorithmUseCase>().execute(algorithm)
    }

    val position get() = koin.get<GetCurrentPositionUseCase>().execute().value!!
    val point get() = position.currentCoordinates
    val trajectory get() = koin.get<GetTrajectoryUseCase>().execute().value
    val time get() = begin.elapsedNow()

    fun run(block: suspend TestScope.() -> Unit) = runTest(StandardTestDispatcher(scheduler), 30.seconds, block)

    suspend fun start(
        location: Int,
        point: Point,
        degrees: Double = 0.0,
        lidar: LidarConfiguration? = defaultLidar,
        extraWalls: List<Line> = emptyList(),
    ) {
        lidar?.let { koin.get<SetupLidarConfigurationUseCase>().execute(it) }
        val chosen = koin.get<GetLocationsUseCase>().execute()[location]
        walls = chosen.walls + extraWalls
        koin.get<SetSampleLocationUseCase>()
            .execute(chosen.copy(walls = walls, start = Position(point, TiltAngle.ofDegrees(degrees))))
        searches = 0
        scans.clear()
        plannedPaths.clear()
        track.clear()
        track.add(Moment(time, position))
    }

    fun setGoal(goal: Point) = koin.get<SetGoalPointUseCase>().execute(goal)

    suspend fun drive(goal: Point) {
        setGoal(goal)
        koin.get<MoveToGoalUseCase>().execute()
    }

    /** Manual driving. */
    suspend fun hold(motion: Motion, duration: Duration) {
        val start = time
        koin.get<DriveUseCase>().execute { motion.takeIf { time - start <= duration } }
    }

    /** The robot has never touched a wall or jumped. */
    fun checkSteps() = steps.forEach { step ->
        // The last step of the autopilot puts the robot exactly at the goal
        assertTrue("${step.way} in ${step.seconds} s", step.distance <= Robot.SPEED * step.seconds + 0.01 + 1e-6)
        assertTrue("${step.turn} degrees in ${step.seconds} s", step.turn <= Robot.ANGULAR_SPEED * step.seconds + 1e-6)
        walls.forEach { wall ->
            assertTrue("${step.way} crosses $wall", step.distance == 0.0 || !isLineIntersection(step.way, wall))
            val before = getDistance(step.from.point, wall)
            assertTrue("${step.way} touches $wall", getDistance(step.way, wall) >= minOf(before, Robot.RADIUS) - 1e-6)
        }
    }

    private inner class RecordingPositions(
        private val positions: CurrentPositionRepository = CurrentPositionRepositoryImpl(),
    ) : CurrentPositionRepository by positions {
        override fun setCurrentPosition(position: Position) {
            positions.setCurrentPosition(position)
            track.add(Moment(time, position))
        }
    }

    private inner class RecordingScans(private val lidar: LidarDataRepository = LidarDataRepositoryImpl()) :
        LidarDataRepository by lidar {
        override fun setScanResult(result: ScanResult) {
            lidar.setScanResult(result)
            scans.add(result.position)
        }
    }

    private inner class RecordingPlans(private val plans: PlannedPathRepository = PlannedPathRepositoryImpl()) :
        PlannedPathRepository by plans {
        override fun setPath(path: List<Point>) {
            // Nobody hears about a path that is set again
            if (path != plans.getPath().value) plannedPaths.add(path)
            plans.setPath(path)
        }
    }

    private inner class CountingPaths(private val paths: PathRepository) : PathRepository by paths {
        override suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean): List<Point> {
            searches++
            return paths.getPath(start, goal, isReachable)
        }
    }
}
