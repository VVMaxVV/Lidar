package useCase

import di.dataModule
import di.domainModule
import kotlinx.coroutines.runBlocking
import model.LidarConfiguration
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Test
import org.koin.dsl.koinApplication

/** A scan with the real locations and repositories. */
internal class ScanTest {
    private val koin = koinApplication { modules(dataModule(), domainModule()) }.koin

    @Test
    fun `GIVEN wide fov and rotated robot THEN a wall near the maximum range is seen`() = runBlocking {
        // The first location: its top wall is at y = 20, 29 away from the robot
        koin.get<SetupLidarConfigurationUseCase>().execute(LidarConfiguration(32, 160.0, 30.0))

        koin.get<SetCurrentPositionUseCase>().execute(Position(Point(0, -9), TiltAngle.ofDegrees(40.0)))

        assertEquals(6, koin.get<GetScanResultUseCase>().execute().value.hits.count { it.y > 19.9 })
    }
}
