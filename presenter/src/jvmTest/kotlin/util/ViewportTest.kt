package util

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

internal class ViewportTest {
    @Test
    fun `GIVEN centered viewport THEN world origin is in the middle and Y points up`() {
        val viewport = Viewport.centered(Size(400f, 400f), halfExtent = 50f)

        assertEquals(Offset(200f, 200f), viewport.toScreen(Offset(0f, 0f)))
        assertEquals(Offset(400f, 0f), viewport.toScreen(Offset(50f, 50f)))
        assertEquals(Offset(0f, 400f), viewport.toScreen(Offset(-50f, -50f)))
    }

    @Test
    fun `GIVEN sensor viewport THEN sensor is at the bottom centre`() {
        val viewport = Viewport.sensor(Size(600f, 400f), halfWidth = 20f, depth = 40f)

        assertEquals(Offset(300f, 400f), viewport.toScreen(Offset(0f, 0f)))
        assertEquals(Offset(0f, 0f), viewport.toScreen(Offset(-20f, 40f)))
        assertEquals(Offset(600f, 200f), viewport.toScreen(Offset(20f, 20f)))
    }
}
