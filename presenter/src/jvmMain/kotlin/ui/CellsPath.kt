package ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import model.Point
import util.Viewport

/** In units, there is a gap between two cells. */
private const val CELL_SIZE = 0.84f

/** The drawn cells of a path search. There can be thousands, so they are built again only after another search. */
internal class CellsPath {
    private var centres: List<Point>? = null
    private var viewport: Viewport? = null
    private var path = Path()

    fun get(centres: List<Point>, viewport: Viewport): Path {
        if (centres !== this.centres || viewport != this.viewport) {
            path = build(centres, viewport)
            this.centres = centres
            this.viewport = viewport
        }
        return path
    }

    private fun build(centres: List<Point>, viewport: Viewport) = Path().apply {
        val half = CELL_SIZE / 2 * viewport.scale
        centres.forEach {
            val centre = viewport.toScreen(it)
            addRect(Rect(centre - Offset(half, half), centre + Offset(half, half)))
        }
    }
}
