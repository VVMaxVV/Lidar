package ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test
import util.Viewport

internal class WayPathTest {
    private val way = WayPath()
    private val points = listOf(Point(0, 0), Point(10, 5))
    private val viewport = Viewport(Offset(100f, 100f), scale = 2f)

    @Test
    fun `GIVEN the same points and viewport THEN the path is not built again`() {
        val path = way.get(points, viewport)

        assertEquals(Rect(100f, 90f, 120f, 100f), path.getBounds())
        assertSame(path, way.get(points, viewport.copy()))
    }

    @Test
    fun `GIVEN a new point THEN the path goes to it`() {
        val path = way.get(points, viewport)

        val longer = way.get(points + Point(20, 5), viewport)

        assertNotSame(path, longer)
        assertEquals(Rect(100f, 90f, 140f, 100f), longer.getBounds())
    }

    @Test
    fun `GIVEN another viewport THEN the path moves with the map`() {
        way.get(points, viewport)

        assertEquals(Rect(0f, -20f, 40f, 0f), way.get(points, Viewport(Offset.Zero, scale = 4f)).getBounds())
    }
}
