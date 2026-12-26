package ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import model.LidarConfiguration
import util.Viewport
import util.toRadians
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

// The picture is 100 parts deep. A narrow field of view does not make it bigger than this half width does.
private const val DEPTH = 100
private const val MIN_HALF_WIDTH = 55.0
private const val SIDE_SPACE = 24
private const val HEIGHT = DEPTH + 8
private const val BOTTOM_SPACE = 4

/** Room for the caption above and for the lowest label below. */
private val TOP = 48.dp
private val BOTTOM = 16.dp
private val LABEL_GAP = 6.dp

/** Below this range whole numbers would be the same for different arcs. */
private const val SHORT_RANGE = 10

/**
 * @param radii of the arcs, the last one is the visible range
 * @param labels of the arcs from the last to the first, without those that have no room in a small window
 */
internal class SensorScale(val viewport: Viewport, val radii: List<Float>, val labels: List<MapLabel>)

/** Fits the whole field of view and its labels into the [canvas]. */
internal fun getSensorScale(
    view: LidarConfiguration,
    canvas: Size,
    density: Density,
    measure: (String) -> TextLayoutResult,
): SensorScale = with(density) {
    val half = (view.horizontalFov / 2).toRadians()
    val texts = (1..3).map { measure(rangeText(view.maxRange * it / 3, view.maxRange)) }
    val halfWidth = max(MIN_HALF_WIDTH, DEPTH * sin(half)).toFloat()
    val labelSpace = LABEL_GAP.toPx() * 2 + texts.maxOf { it.size.width }
    val height = canvas.height - (TOP + BOTTOM).toPx()
    val part = minOf(
        canvas.width / 2 / (halfWidth + SIDE_SPACE),
        (canvas.width / 2 - labelSpace) / halfWidth,
        height / HEIGHT,
    ).coerceAtLeast(0f)

    val bottom = TOP.toPx() + (height + HEIGHT * part) / 2
    val sensor = Offset(canvas.width / 2, bottom - BOTTOM_SPACE * part)
    val radii = (1..3).map { DEPTH * part * it / 3 }
    val labels = radii.zip(texts) { radius, text ->
        MapLabel(text, sensor + besideEdge(radius, half, text, LABEL_GAP.toPx()))
    }
    val shown = labels.asReversed().fold(emptyList<MapLabel>()) { kept, label ->
        val area = label.bounds.inflate(LABEL_GAP.toPx() / 2)
        if (kept.any { it.bounds.overlaps(area) }) kept else kept + label
    }
    SensorScale(Viewport(sensor, (DEPTH * part / view.maxRange).toFloat()), radii, shown)
}

/** Puts a label outside the right edge of the field of view: next to a steep edge, under a flat one. */
private fun besideEdge(radius: Float, half: Double, text: TextLayoutResult, gap: Float): Offset {
    val outwards = Offset(cos(half).toFloat(), sin(half).toFloat())
    val width = text.size.width / 2f
    val height = text.size.height / 2f
    val distance = gap + width * outwards.x + height * outwards.y
    return Offset(radius * outwards.y, -radius * outwards.x) + outwards * distance - Offset(width, height)
}

private fun rangeText(range: Double, longest: Double) =
    if (longest < SHORT_RANGE) "${shortNumber(range)} m" else "${range.roundToInt()} m"

/** With one digit after the point, but only if it is needed. */
internal fun shortNumber(value: Double) = "%.1f".format(Locale.US, value).removeSuffix(".0")
