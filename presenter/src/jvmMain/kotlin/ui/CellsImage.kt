package ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import model.Point
import util.Viewport
import kotlin.math.ceil
import kotlin.math.floor

/** In units, there is a gap between two cells. */
private const val CELL_SIZE = 0.84f

/**
 * The drawn cells of a path search. There can be tens of thousands, too many to draw in every frame,
 * so a frame gets a picture of them. It has the pixels of the map, and only the part where the cells are.
 */
internal class CellsImage {
    private data class Picture(val image: ImageBitmap, val topLeft: Offset)

    private var centres: List<Point>? = null
    private var look: Any? = null
    private var picture: Picture? = null

    fun draw(scope: DrawScope, centres: List<Point>, viewport: Viewport, color: Color) {
        val look = Triple(viewport, scope.size, color)
        if (centres !== this.centres || look != this.look) {
            clear()
            picture = paint(centres, viewport, scope.size, color)
            this.centres = centres
            this.look = look
        }
        picture?.let { (image, topLeft) -> scope.drawImage(image, topLeft) }
    }

    /** Frees the memory at once: it is not on the heap, so the garbage collector would not hurry. */
    fun clear() {
        picture?.image?.asSkiaBitmap()?.close()
        picture = null
        centres = null
        look = null
    }

    private fun paint(centres: List<Point>, viewport: Viewport, map: Size, color: Color): Picture? {
        val cells = Path()
        val half = CELL_SIZE / 2 * viewport.scale
        centres.forEach {
            val centre = viewport.toScreen(it)
            cells.addRect(Rect(centre - Offset(half, half), centre + Offset(half, half)))
        }
        // Whole pixels, so that the picture is as sharp as the cells themselves
        val visible = cells.getBounds().intersect(map.toRect())
        val topLeft = Offset(floor(visible.left), floor(visible.top))
        val width = ceil(visible.right - topLeft.x).toInt()
        val height = ceil(visible.bottom - topLeft.y).toInt()
        if (width <= 0 || height <= 0) return null

        val image = ImageBitmap(width, height)
        Canvas(image).run {
            translate(-topLeft.x, -topLeft.y)
            drawPath(cells, Paint().also { it.color = color })
        }
        // Otherwise every frame would make a copy of it
        image.asSkiaBitmap().setImmutable()
        return Picture(image, topLeft)
    }
}
