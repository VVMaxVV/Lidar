package benchmark

import di.dataModule
import di.domainModule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import model.LidarConfiguration
import model.PathAlgorithm
import model.Point
import model.Position
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import repository.PathRepository
import useCase.GetLocationsUseCase
import useCase.MoveToGoalUseCase
import useCase.SetGoalPointUseCase
import useCase.SetSampleLocationUseCase
import useCase.SetupLidarConfigurationUseCase
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

/** What a drive asks of the path search. Every algorithm gets exactly the same. */
private sealed interface Request {
    class AddObstacles(val points: List<Point>) : Request

    /** @property reachable what the check of the walls has told about the points: it is not measured */
    class Search(val start: Position, val goal: Point, val reachable: Map<Point, Boolean>) : Request
}

private fun newPathRepository(): PathRepository = koinApplication { modules(dataModule(), domainModule()) }.koin.get()

private class RecordingPaths(private val paths: PathRepository = newPathRepository()) : PathRepository by paths {
    val requests = mutableListOf<Request>()

    override suspend fun addObstacle(list: List<Point>) {
        requests += Request.AddObstacles(list)
        paths.addObstacle(list)
    }

    override suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean): List<Point> {
        val reachable = mutableMapOf<Point, Boolean>()
        requests += Request.Search(start, goal, reachable)
        return paths.getPath(start, goal) { point -> reachable.getOrPut(point) { isReachable(point) } }
    }
}

/** All searches of one drive over the large location, where the map grows and the path is planned again. */
class IncrementalBenchmark {
    @Test
    fun incremental() = measureDrive("incremental", Point(80, 15))

    /** Here every new wall closes a long way, and A* looks again at all the cells before it. */
    @Test
    fun incrementalDeadEnds() = measureDrive("incrementalDeadEnds", Point(-87, 22))

    private fun measureDrive(name: String, goal: Point) {
        val requests = recordDrive(goal)
        report("$name.searches", requests.count { it is Request.Search })
        measure("$name.aStar", requests, PathAlgorithm.A_STAR)
        measure("$name.dStar", requests, PathAlgorithm.D_STAR_LITE)
    }

    /** Drives with A*, in virtual time, so the requests are always the same. */
    private fun recordDrive(goal: Point): List<Request> {
        val scheduler = TestCoroutineScheduler()
        val paths = RecordingPaths()
        val koin = koinApplication {
            modules(
                dataModule(),
                domainModule(),
                module {
                    single<TimeSource> { scheduler.timeSource }
                    single<CoroutineDispatcher> { StandardTestDispatcher(scheduler) }
                    single<PathRepository> { paths }
                },
            )
        }.koin
        runTest(StandardTestDispatcher(scheduler), timeout = 1.minutes) {
            koin.get<SetupLidarConfigurationUseCase>().execute(LidarConfiguration(16, 48.0, 50.0))
            koin.get<SetSampleLocationUseCase>().execute(koin.get<GetLocationsUseCase>().execute()[3])
            koin.get<SetGoalPointUseCase>().execute(goal)
            koin.get<MoveToGoalUseCase>().execute()
        }
        return paths.requests
    }

    private fun measure(name: String, requests: List<Request>, algorithm: PathAlgorithm) = runBlocking {
        val paths = newPathRepository()
        paths.setAlgorithm(algorithm)
        repeat(WARMUP) { replay(paths, requests) }
        val total = Usage()
        repeat(ITERATIONS) { replay(paths, requests, total) }
        report("$name.microsPerSearch", total.nanos / 1e3 / total.searches)
        report("$name.allocatedKBPerSearch", total.bytes / 1e3 / total.searches)
        report("$name.cellsPerSearch", countCells(paths, requests))
    }

    private class Usage {
        var searches = 0
        var nanos = 0L
        var bytes = 0L
    }

    /** One drive from an empty map. Only the searches are measured. */
    private suspend fun replay(paths: PathRepository, requests: List<Request>, usage: Usage = Usage()) {
        paths.clearMemorySpace()
        requests.forEach { request ->
            when (request) {
                is Request.AddObstacles -> paths.addObstacle(request.points)
                is Request.Search -> {
                    val allocated = allocatedBytes()
                    val start = System.nanoTime()
                    val path = paths.getPath(request.start, request.goal, request.reachable::getValue)
                    usage.nanos += System.nanoTime() - start
                    usage.bytes += allocatedBytes() - allocated
                    usage.searches++
                    check(path.isNotEmpty())
                }
            }
        }
    }

    private suspend fun countCells(paths: PathRepository, requests: List<Request>): Double {
        val cells = mutableListOf<Int>()
        paths.clearMemorySpace()
        requests.forEach { request ->
            when (request) {
                is Request.AddObstacles -> paths.addObstacle(request.points)
                is Request.Search -> {
                    paths.getPath(request.start, request.goal, request.reachable::getValue)
                    cells += checkNotNull(paths.getExploredCells().value).centres.size
                }
            }
        }
        return cells.average()
    }

    private companion object {
        const val WARMUP = 100
        const val ITERATIONS = 100
    }
}
