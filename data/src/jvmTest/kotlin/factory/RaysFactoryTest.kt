package factory

import model.Point
import model.Position
import model.RayTracingConfiguration
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Test

internal class RaysFactoryTest {
    @Test
    fun `GIVEN a single ray THEN it looks straight ahead`() {
        val ray = RaysFactory().get(RayTracingConfiguration(1, 48, 50), Position(Point(0f, 0f), TiltAngle(0))).single()

        assertEquals(0f, ray.end.x, 0.001f)
        assertEquals(50f, ray.end.y, 0.001f)
    }
}
