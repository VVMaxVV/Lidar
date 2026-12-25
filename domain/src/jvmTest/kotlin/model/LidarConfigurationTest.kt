package model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

internal class LidarConfigurationTest {
    @Test
    fun `GIVEN values a lidar can have THEN they are accepted`() {
        assertEquals(3.0, LidarConfiguration(16, 48.0, 50.0).sectorAngle, 0.0)
        LidarConfiguration(1, LidarConfiguration.MAX_HORIZONTAL_FOV, 0.01)
    }

    @Test
    fun `GIVEN values no lidar can have THEN they are rejected`() {
        val valid = LidarConfiguration(16, 48.0, 50.0)
        listOf(0, -1).forEach { assertRejected { valid.copy(sectors = it) } }
        listOf(0.0, -1.0, 361.0, Double.NaN).forEach { assertRejected { valid.copy(horizontalFov = it) } }
        listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY).forEach {
            assertRejected { valid.copy(maxRange = it) }
        }
    }

    private fun assertRejected(block: () -> Unit) {
        assertThrows(IllegalArgumentException::class.java) { block() }
    }
}
