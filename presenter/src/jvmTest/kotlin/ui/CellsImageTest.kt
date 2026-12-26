package ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.Density
import model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ui.Pixels.Companion.isNear
import util.Viewport

internal class CellsImageTest {
    private val cells = CellsImage()
    private var centres by mutableStateOf((0..8).flatMap { x -> (0..5).map { Point(x, it) } })

    // The edges of the cells are between the pixels, and a part of the cells is outside
    private var viewport by mutableStateOf(Viewport(Offset(20.3f, 60.7f), scale = 9.1f))
    private var color by mutableStateOf(Color.Red.copy(alpha = 0.2f))

    /** What [draw] shows in every state that [change] goes through. */
    private fun render(draw: DrawScope.() -> Unit, vararg changes: () -> Unit): List<Pixels> {
        val scene = ImageComposeScene(90, 70, Density(2f)) { Canvas(Modifier.fillMaxSize()) { draw() } }
        try {
            return (listOf({}) + changes).mapIndexed { index, change ->
                change()
                Pixels(scene.render(index * 16_000_000L).use { it.toComposeImageBitmap() })
            }
        } finally {
            scene.close()
        }
    }

    private val drawPicture: DrawScope.() -> Unit = { cells.draw(this, centres, viewport, color) }

    @Test
    fun `the picture is as sharp as the cells themselves`() {
        val picture = render(drawPicture).single()

        val direct = render({
            val size = 0.84f * viewport.scale
            val path = Path()
            centres.forEach {
                path.addRect(Rect(viewport.toScreen(it) - Offset(size / 2, size / 2), Size(size, size)))
            }
            drawPath(path, color)
        }).single()
        assertTrue(direct.all.toSet().size > 2)
        picture.all.zip(direct.all).forEach { (first, second) ->
            assertEquals(second.alpha, first.alpha, 0.01f)
        }
    }

    @Test
    fun `the picture follows the cells, the map and the color`() {
        val place = viewport.toScreen(Point(1, 1))
        val moved = Viewport(Offset(24.8f, 60.7f), scale = 9.1f)

        val (first, dark, other, shifted) = render(
            drawPicture,
            { color = Color.Blue.copy(alpha = 0.5f) },
            { centres = listOf(Point(3, 3)) },
            { viewport = moved },
        )

        assertEquals(0.2f, first.spotAt(place)!!.alpha, 0.01f)
        assertTrue(first.spotAt(place)!!.copy(alpha = 1f).isNear(Color.Red))
        assertEquals(0.5f, dark.spotAt(place)!!.alpha, 0.01f)
        assertTrue(dark.spotAt(place)!!.copy(alpha = 1f).isNear(Color.Blue))
        assertEquals(0f, other.spotAt(place)!!.alpha, 0f)
        assertNotEquals(0f, other.spotAt(viewport.toScreen(Point(3, 3)) - Offset(4.5f, 0f))?.alpha)
        assertNotEquals(0f, shifted.spotAt(moved.toScreen(Point(3, 3)))!!.alpha)
    }

    @Test
    fun `the picture is made again after it was freed`() {
        val (before, after) = render({
            cells.draw(this, centres, viewport, color)
            cells.clear()
        }, { viewport = viewport.copy() })

        assertEquals(before.all, after.all)
        assertTrue(before.all.any { it.alpha > 0 })
    }

    @Test
    fun `cells outside the map draw nothing`() {
        centres = listOf(Point(500, 500))

        assertTrue(render(drawPicture).single().all.all { it.alpha == 0f })
    }
}
