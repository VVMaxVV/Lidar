package factory

import org.junit.Assert.assertEquals
import org.junit.Test

internal class RaysFactoryTest {
    @Test
    fun `GIVEN a single ray THEN it looks straight ahead`() {
        val ray = RaysFactory().get(count = 1, fov = 48.0, length = 50.0).single()

        assertEquals(0.0, ray.end.x, 0.001)
        assertEquals(50.0, ray.end.y, 0.001)
    }
}
