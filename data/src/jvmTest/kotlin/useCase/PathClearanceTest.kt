package useCase

import di.dataModule
import di.domainModule
import kotlinx.coroutines.runBlocking
import model.Line
import model.Point
import model.Position
import model.TiltAngle
import model.sealedClass.LocationSample
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import repository.CurrentPositionRepository
import repository.ObstaclesRepository
import repository.PathRepository
import util.getDistance
import kotlin.random.Random

/** The path search knows only detections, the collision check knows the walls. Both have to agree. */
internal class PathClearanceTest {
    private var walls = emptyList<Line>()

    private val koin = koinApplication {
        modules(
            dataModule(),
            domainModule(),
            module {
                single<ObstaclesRepository> {
                    object : ObstaclesRepository {
                        override fun getLinesWithinPoints(firstPoint: Point, secondPoint: Point) = walls
                        override fun setLocationSample(locationSample: LocationSample) = Unit
                    }
                }
            },
        )
    }.koin

    private fun Random.point() = Point(nextDouble(-10.0, 10.0), nextDouble(-10.0, 10.0))

    private fun isFarFromWalls(point: Point) = walls.all { getDistance(point, it) > 1.5 }

    private suspend fun isMovePossible(from: Point, to: Point): Boolean {
        koin.get<CurrentPositionRepository>().setCurrentPosition(Position(from, TiltAngle.ofDegrees(0.0)))
        return koin.get<IsMovePossibleUseCase>().execute(to)
    }

    @Test
    fun `GIVEN seen walls in any direction THEN the robot can drive every planned path`() = runBlocking {
        val random = Random(1)
        var paths = 0
        repeat(300) {
            walls = List(6) {
                val start = random.point()
                Line(start, start.atDistance(random.nextDouble(1.0, 10.0), random.nextDouble(360.0)))
            }
            koin.get<PathRepository>().clearMemorySpace()
            koin.get<PathRepository>().addObstacle(
                walls.flatMap { wall ->
                    val dx = wall.endPoint.x - wall.startPoint.x
                    val dy = wall.endPoint.y - wall.startPoint.y
                    (0..60).map { wall.startPoint.movedBy(dx * it / 60, dy * it / 60) }
                },
            )

            // Far enough to be sure that its cell is free
            val start = generateSequence { random.point() }.first { isFarFromWalls(it) }

            val path = koin.get<GetPathUseCase>().execute(start, random.point())

            path.zipWithNext { from, to -> assertTrue("$from -> $to", isMovePossible(from, to)) }
            if (path.size > 1) paths++
        }
        assertTrue("$paths paths", paths > 150)
    }
}
