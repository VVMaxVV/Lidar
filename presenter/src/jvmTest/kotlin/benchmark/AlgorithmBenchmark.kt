package benchmark

import di.dataModule
import di.domainModule
import kotlinx.coroutines.runBlocking
import model.LidarConfiguration
import model.PathAlgorithm
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Test
import org.koin.dsl.koinApplication
import repository.LocationRepository
import repository.ObstaclesRepository
import repository.PathRepository
import useCase.SetCurrentPositionUseCase
import useCase.SetupLidarConfigurationUseCase

/** Ray tracing and the path search alone, without the UI. */
class AlgorithmBenchmark {
    @Test
    fun algorithms() {
        val koin = koinApplication { modules(dataModule(), domainModule()) }.koin
        val setPosition = koin.get<SetCurrentPositionUseCase>()
        val path = koin.get<PathRepository>()
        koin.get<ObstaclesRepository>().setLocation(koin.get<LocationRepository>().getLocations()[2])
        runBlocking {
            koin.get<SetupLidarConfigurationUseCase>().execute(LidarConfiguration(16, 48.0, 50.0))
            var angle = 0
            measure("scan", warmup = 5_000, iterations = 20_000) {
                angle = (angle + 5) % 360
                setPosition.execute(Position(Point(0, 0), TiltAngle.ofDegrees(angle.toDouble())))
            }
            path.clearMemorySpace()
            val start = Position(Point(0, 0), TiltAngle.ofDegrees(0.0))
            // A wall between start and goal, so that A* has to go around it.
            path.addObstacle((-20..20).map { Point(-7, it) })
            measure("aStarAroundWall", warmup = 20, iterations = 100) {
                check(path.getPath(start, Point(-15, 0)) { true }.isNotEmpty())
            }
            measureDStar("dStarFullAroundWall", path, warmup = 20, iterations = 100) {
                check(path.getPath(start, Point(-15, 0)) { true }.isNotEmpty())
            }
            // A closed box around the goal; the two far points keep the searched area 100x100.
            path.addObstacle(
                (-2..2).flatMap {
                    listOf(Point(it - 15, -2), Point(it - 15, 2), Point(-17, it), Point(-13, it))
                },
            )
            path.addObstacle(listOf(Point(-49, -49), Point(48, 48)))
            measure("aStarUnreachable", warmup = 1, iterations = 5) {
                check(path.getPath(start, Point(-15, 0)) { true }.isEmpty())
            }
            measureDStar("dStarFullUnreachable", path, warmup = 1, iterations = 5) {
                check(path.getPath(start, Point(-15, 0)) { true }.isEmpty())
            }
        }
    }

    /** D* Lite from the beginning: if it remembered the last search, there would be nothing left to do. */
    private suspend fun measureDStar(
        name: String,
        path: PathRepository,
        warmup: Int,
        iterations: Int,
        search: suspend () -> Unit,
    ) {
        path.setAlgorithm(PathAlgorithm.D_STAR_LITE)
        measure(name, warmup, iterations) {
            path.forgetSearch()
            search()
        }
        path.setAlgorithm(PathAlgorithm.A_STAR)
    }

    private suspend fun measure(name: String, warmup: Int, iterations: Int, block: suspend () -> Unit) {
        repeat(warmup) { block() }
        val allocated = allocatedBytes()
        val start = System.nanoTime()
        repeat(iterations) { block() }
        report("$name.microsPerCall", (System.nanoTime() - start) / 1e3 / iterations)
        report("$name.allocatedKBPerCall", (allocatedBytes() - allocated) / 1e3 / iterations)
    }
}
