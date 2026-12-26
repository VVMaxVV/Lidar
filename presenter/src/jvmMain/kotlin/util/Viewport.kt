package util

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import model.AABBBox
import model.Point
import kotlin.math.min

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

        /** All of the [bounds] is in the middle of the canvas, with a [margin] in pixels around it. */
        fun around(bounds: AABBBox, canvas: Size, margin: Float): Viewport {
            val (left, top) = bounds.firstPoint
            val (right, bottom) = bounds.secondPoint
            // A single wall has no width or no height
            val scale = min(
                (canvas.width - 2 * margin).coerceAtLeast(1f) / (right - left).coerceAtLeast(1.0).toFloat(),
                (canvas.height - 2 * margin).coerceAtLeast(1f) / (top - bottom).coerceAtLeast(1.0).toFloat(),
            )
            return centeredAt(Point((left + right) / 2, (top + bottom) / 2), canvas, scale)
        }
    }
}
