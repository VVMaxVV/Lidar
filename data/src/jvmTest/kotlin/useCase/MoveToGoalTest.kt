package useCase

import di.dataModule
import di.domainModule
import exception.PathNotExistException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import model.LidarConfiguration
import model.Point
import model.Position
import model.TiltAngle
import model.sealedClass.LocationSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.koin.dsl.koinApplication
import kotlin.time.Duration.Companion.seconds

/** The autopilot with the real locations and repositories. Its pauses take no real time. */
internal class MoveToGoalTest {
    private val koin = koinApplication { modules(dataModule(), domainModule()) }.koin

    private val position get() = koin.get<GetCurrentPositionUseCase>().execute().value!!

    private suspend fun start(sample: LocationSample, point: Point, degrees: Double = 0.0) {
        koin.get<SetupLidarConfigurationUseCase>().execute(LidarConfiguration(16, 48.0, 50.0))
        koin.get<SetSampleLocationUseCase>().execute(sample)
        koin.get<SetCurrentPositionUseCase>().execute(Position(point, TiltAngle.ofDegrees(degrees)))
    }

    private fun drive(goal: Point) = runTest(timeout = 10.seconds) {
        koin.get<SetGoalPointUseCase>().execute(goal)
        koin.get<MoveToGoalUseCase>().execute()
    }

    @Test
    fun `GIVEN gap in a wall THEN the robot passes it with its size`() {
        runBlocking { start(LocationSample.ThirdSample, Point(0, 0)) }

        drive(Point(-15, 0))

        assertEquals(Point(-15, 0), position.currentCoordinates)
    }

    @Test
    fun `GIVEN start between cells THEN the robot does not keep the offset next to walls`() {
        runBlocking { start(LocationSample.ThirdSample, Point(9.45, 5.55), 90.0) }

        drive(Point(5, 9))

        assertEquals(Point(5, 9), position.currentCoordinates)
    }

    @Test
    fun `GIVEN goal on a wall THEN there is no path`() {
        runBlocking { start(LocationSample.SecondSample, Point(0, 0)) }

        assertThrows(PathNotExistException::class.java) { drive(Point(0, 7)) }
    }
}
