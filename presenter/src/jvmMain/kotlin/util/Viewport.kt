package util

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import model.Point

/**
 * Maps world coordinates (Y axis points up) to canvas pixels (Y axis points down).
 *
 * @param origin pixel position of the world point (0, 0)
 * @param scaleX pixels per world unit along X
 * @param scaleY pixels per world unit along Y
 */
internal data class Viewport(val origin: Offset, val scaleX: Float, val scaleY: Float) {
    fun toScreen(world: Offset) = Offset(origin.x + world.x * scaleX, origin.y - world.y * scaleY)

    fun toScreen(world: Point) = toScreen(Offset(world.x.toFloat(), world.y.toFloat()))

    companion object {
        /** World (0, 0) is in the middle of the canvas, [halfExtent] units reach each edge. */
        fun centered(canvas: Size, halfExtent: Float) = Viewport(
            origin = Offset(canvas.width / 2, canvas.height / 2),
            scaleX = canvas.width / (2 * halfExtent),
            scaleY = canvas.height / (2 * halfExtent),
        )

        /** World (0, 0) is at the bottom centre: the view of a sensor looking up. */
        fun sensor(canvas: Size, halfWidth: Float, depth: Float) = Viewport(
            origin = Offset(canvas.width / 2, canvas.height),
            scaleX = canvas.width / (2 * halfWidth),
            scaleY = canvas.height / depth,
        )
    }
}
