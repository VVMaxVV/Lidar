package viewModel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

internal class LidarSettingsTest {
    private val defaults = LidarSettings()

    @Test
    fun `GIVEN a value between two steps THEN it goes to the next step in each direction`() {
        val settings = LidarParameter.FOV.set(defaults, 50)

        assertEquals(50, settings.fov)
        assertEquals(64, LidarParameter.FOV.stepUp(settings).fov)
        assertEquals(48, LidarParameter.FOV.stepDown(settings).fov)
        assertEquals(64, LidarParameter.FOV.stepUp(defaults).fov)
        assertEquals(32, LidarParameter.FOV.stepDown(defaults).fov)
    }

    @Test
    fun `GIVEN the end of a range THEN a parameter stays in it and the others do not change`() {
        for (parameter in LidarParameter.entries) {
            val lowest = parameter.set(defaults, -1)
            val highest = parameter.set(defaults, 1000)

            assertEquals(parameter.range.first, parameter.of(parameter.stepDown(lowest)))
            assertEquals(parameter.range.last, parameter.of(parameter.stepUp(highest)))
            assertEquals(defaults, parameter.set(highest, parameter.of(defaults)))
        }
    }

    @Test
    fun `GIVEN impossible values THEN there are no such settings`() {
        assertThrows(IllegalArgumentException::class.java) { LidarSettings(sectors = 0) }
        assertThrows(IllegalArgumentException::class.java) { LidarSettings(fov = 161) }
    }
}
