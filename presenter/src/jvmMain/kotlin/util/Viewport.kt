package util

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import model.Point

/**
 * Maps world coordinates (Y axis points up) to canvas pixels (Y axis points down).
 *
 * @param origin pixel position of the world point (0, 0)
 * @param scale pixels per world unit, the same along both axes
 */
internal data class Viewport(val origin: Offset, val scale: Float) {
    fun toScreen(world: Point) = Offset(origin.x + world.x.toFloat() * scale, origin.y - world.y.toFloat() * scale)

    fun toWorld(screen: Offset) =
        Point(((screen.x - origin.x) / scale).toDouble(), ((origin.y - screen.y) / scale).toDouble())

    companion object {
        /** The world point [center] is in the middle of the canvas. */
        fun centeredAt(center: Point, canvas: Size, scale: Float) = Viewport(
            origin = Offset(
                canvas.width / 2 - center.x.toFloat() * scale,
                canvas.height / 2 + center.y.toFloat() * scale,
            ),
            scale = scale,
        )
    }
}
