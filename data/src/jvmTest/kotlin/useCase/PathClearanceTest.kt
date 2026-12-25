package useCase

import di.dataModule
import di.domainModule
import kotlinx.coroutines.runBlocking
import model.Line
import model.Location
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import repository.CurrentPositionRepository
import repository.ObstaclesRepository
import repository.PathRepository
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
                        override fun setLocation(location: Location) = Unit
                    }
                }
            },
        )
    }.koin

    private fun Random.point() = Point(nextDouble(-10.0, 10.0), nextDouble(-10.0, 10.0))

    private suspend fun isMovePossible(from: Point, to: Point): Boolean {
        koin.get<CurrentPositionRepository>().setCurrentPosition(Position(from, TiltAngle.ofDegrees(0.0)))
        return koin.get<IsMovePossibleUseCase>().execute(to)
    }

    private suspend fun seeWalls() {
        koin.get<PathRepository>().clearMemorySpace()
        koin.get<PathRepository>().addObstacle(
            walls.flatMap { wall ->
                val dx = wall.endPoint.x - wall.startPoint.x
                val dy = wall.endPoint.y - wall.startPoint.y
                (0..60).map { wall.startPoint.movedBy(dx * it / 60, dy * it / 60) }
            },
        )
    }

    @Test
    fun `GIVEN every free cell around is out of reach THEN the robot first makes room for itself`() = runBlocking {
        walls = listOf(Line(Point(0.0, 10.0), Point(9.5, 10.0)), Line(Point(-1.5, 9.0), Point(5.0, 9.0)))
        seeWalls()
        val start = Point(0.405, 9.403)
        val goal = Point(-1, -4)

        val path = koin.get<GetPathUseCase>().execute(Position(start, TiltAngle.ofDegrees(0.0)), goal)

        (listOf(start) + path).zipWithNext { from, to -> assertTrue("$from -> $to", isMovePossible(from, to)) }
        assertEquals(goal, path.last())
        assertEquals(0.3, start.getDistance(path.first()), 1e-9)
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
            seeWalls()

            val start = random.point()
            val heading = TiltAngle.ofDegrees(random.nextDouble(360.0))

            val path = koin.get<GetPathUseCase>().execute(Position(start, heading), random.point())

            if (path.isNotEmpty()) assertTrue("Start $start -> ${path.first()}", isMovePossible(start, path.first()))
            path.zipWithNext { from, to -> assertTrue("$from -> $to", isMovePossible(from, to)) }
            // A clear straight way is a path of one point
            if (path.isNotEmpty()) paths++
        }
        assertTrue("$paths paths", paths > 150)
    }
}
