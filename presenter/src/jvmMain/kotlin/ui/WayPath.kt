package ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import model.Point
import util.Viewport

/** The drawn trajectory. It can be very long, so it is built again only when it has got a new point. */
internal class WayPath {
    private var points: List<Point>? = null
    private var viewport: Viewport? = null
    private var path = Path()

    fun get(points: List<Point>, viewport: Viewport): Path {
        if (points !== this.points || viewport != this.viewport) {
            path = pathThrough(points.map(viewport::toScreen))
            this.points = points
            this.viewport = viewport
        }
        return path
    }
}

internal fun pathThrough(points: List<Offset>) = Path().apply {
    points.forEachIndexed { index, (x, y) -> if (index == 0) moveTo(x, y) else lineTo(x, y) }
}
