package ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import kotlin.math.abs

/** Longer than any straight part of a letter. */
private const val LINE_LENGTH = 40

/** How much the thickest place of a thin letter can differ from the color of the text, of 255. */
private const val TEXT_TOLERANCE = 8

internal val Color.hex get() = "#%06X".format(toArgb() and 0xFFFFFF)

/**
 * The pixels of an [image]. The smooth edges of letters depend on the system and can have any color between
 * the text and its background, so a single pixel does not tell that something is painted with its color.
 */
internal class Pixels(image: ImageBitmap) {
    private val map = image.toPixelMap()
    private val xs = 0 until map.width
    private val ys = 0 until map.height

    val all: List<Color> = ys.flatMap(::row)

    fun row(y: Int) = xs.map { map[it, y] }

    fun column(x: Int) = ys.map { map[x, it] }

    fun count(color: Color) = all.count { it == color }

    fun hasText(color: Color) = all.any { it.isNear(color) }

    /** The color of the pixel and of everything around it, or null if they differ. */
    fun spotAt(place: Offset): Color? {
        val (x, y) = place.round()
        if (x !in 1 until map.width - 1 || y !in 1 until map.height - 1) return null
        val color = map[x, y]
        return color.takeIf { (-1..1).all { dy -> (-1..1).all { dx -> map[x + dx, y + dy] == color } } }
    }

    fun placesNear(color: Color): Set<IntOffset> =
        ys.flatMap { y -> xs.filter { map[it, y].isNear(color) }.map { IntOffset(it, y) } }.toSet()

    /** Whether the [color] fills a square of 3x3 pixels: the smooth edge of a letter is thinner. */
    fun hasSpot(color: Color) = (1 until map.height - 1).any { y ->
        (1 until map.width - 1).any { x -> map[x, y] == color && spotAt(Offset(x.toFloat(), y.toFloat())) == color }
    }

    fun hasLine(color: Color) = ys.any { row(it).hasRun(color) } || xs.any { column(it).hasRun(color) }

    private fun List<Color>.hasRun(color: Color): Boolean {
        var length = 0
        return any {
            length = if (it == color) length + 1 else 0
            length == LINE_LENGTH
        }
    }

    companion object {
        fun Color.isNear(other: Color) =
            listOf(red - other.red, green - other.green, blue - other.blue).all { abs(it) * 255 <= TEXT_TOLERANCE }
    }
}
