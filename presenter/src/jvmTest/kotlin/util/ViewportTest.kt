package util

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import model.Point
import org.junit.Assert.assertEquals
import org.junit.Test

internal class ViewportTest {
    private val viewport = Viewport.centeredAt(Point(10, 20), Size(400f, 300f), scale = 5f)

    @Test
    fun `GIVEN a center THEN it is in the middle and Y points up`() {
        assertEquals(Offset(200f, 150f), viewport.toScreen(Point(10, 20)))
        assertEquals(Offset(250f, 100f), viewport.toScreen(Point(20, 30)))
        assertEquals(viewport.origin, viewport.toScreen(Point(0, 0)))
    }

    @Test
    fun `GIVEN a place on the screen THEN its world point is found`() {
        listOf(Point(10, 20), Point(-3, 7), Point(0, 0)).forEach {
            assertEquals(it, viewport.toWorld(viewport.toScreen(it)))
        }
    }
}
