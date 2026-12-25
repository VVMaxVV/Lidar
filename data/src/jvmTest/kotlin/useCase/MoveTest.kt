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
}
