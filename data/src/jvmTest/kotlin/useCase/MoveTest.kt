package useCase

import di.dataModule
import di.domainModule
import kotlinx.coroutines.runBlocking
import model.Point
import model.Position
import model.TiltAngle
import model.sealedClass.LocationSample
import model.sealedClass.Movements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.dsl.koinApplication

/** Manual driving with the real locations and repositories. */
internal class MoveTest {
    private val koin = koinApplication { modules(dataModule(), domainModule()) }.koin

    private val position get() = koin.get<GetCurrentPositionUseCase>().execute().value!!

    private suspend fun start(sample: LocationSample, point: Point, degrees: Double = 0.0) {
        koin.get<SetSampleLocationUseCase>().execute(sample)
        koin.get<SetCurrentPositionUseCase>().execute(Position(point, TiltAngle.ofDegrees(degrees)))
    }

    private suspend fun move(movement: Movements, times: Int = 1) =
        repeat(times) { koin.get<MoveUseCase>().execute(movement) }

    @Test
    fun `GIVEN robot at the end of a wall WHEN driving along its line THEN it stops in front of the wall`() =
        runBlocking {
            start(LocationSample.ThirdSample, Point(0, 0))

            move(Movements.MoveRight, 8)
            move(Movements.MoveForward, 7)
            move(Movements.MoveLeft, 5)

            assertEquals(Point(7, 7), position.currentCoordinates)
        }

    @Test
    fun `GIVEN way longer than any fixed zone THEN a wall far from the robot blocks it`() = runBlocking {
        start(LocationSample.ThirdSample, Point(0, 0))

        val isMovePossible = koin.get<IsMovePossibleUseCase>()
        assertFalse(isMovePossible.execute(Point(-15, 0)))
        assertFalse(isMovePossible.execute(Point(30, 0)))
        assertTrue(isMovePossible.execute(Point(-9, 0)))
    }

    @Test
    fun `GIVEN way that touches the end of a wall with the side of the robot THEN it is blocked`() = runBlocking {
        // The end of the wall is at (6, 7)
        start(LocationSample.ThirdSample, Point(6.3, 6.0))
        move(Movements.MoveForward)
        assertEquals(Point(6.3, 6.0), position.currentCoordinates)

        start(LocationSample.ThirdSample, Point(6.5, 6.0))
        move(Movements.MoveForward)
        assertEquals(Point(6.5, 7.0), position.currentCoordinates)
    }
}
