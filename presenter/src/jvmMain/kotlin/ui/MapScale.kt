package ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import model.AABBBox
import model.Line
import model.Point
import util.Viewport
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

/** Free space around the walls: a share of the shorter side of the map, but enough for the labels. */
private const val MARGIN_SHARE = 0.1f
private val MIN_MARGIN = 48.dp

private val LABEL_GAP = 10.dp

/** Labels closer to each other than this could touch. */
private val MIN_LABEL_DISTANCE = 40.dp

/** Units between two labels. The grid has one line more between them. */
private val LABEL_STEPS = generateSequence(1) { it * 10 }.flatMap { sequenceOf(it, it * 2, it * 5) }

/** Finer steps are only for walls that would get fewer than [MIN_LABELS] along one of the axes. */
private const val USUAL_STEP = 10
private const val MIN_LABELS = 2

private val EMPTY_MAP = AABBBox(Point(-10, 10), Point(10, -10))

internal class MapLabel(val text: TextLayoutResult, val topLeft: Offset) {
    val bounds get() = Rect(topLeft, text.size.toSize())
}

/** Everything on the map that depends only on its size and on the walls. */
internal class MapScale(val size: Size, val viewport: Viewport, val grid: Path, val labels: List<MapLabel>)

/** Fits the [walls] into the map. The result is kept until the size of the map changes, not for one frame. */
internal class MapScales(
    walls: List<Line>,
    private val density: Density,
    private val measure: (String) -> TextLayoutResult,
) {
    private val bounds =
        if (walls.isEmpty()) EMPTY_MAP else AABBBox.around(walls.flatMap { listOf(it.startPoint, it.endPoint) })
    private var last: MapScale? = null

    fun at(size: Size): MapScale = last?.takeIf { it.size == size } ?: calculate(size).also { last = it }

    private fun calculate(size: Size): MapScale {
        val viewport = fit(size)
        val step = getLabelStep(viewport.scale)
        return MapScale(size, viewport, getGrid(size, viewport, step / 2.0), getLabels(size, viewport, step))
    }

    private fun getLabelStep(scale: Float): Int {
        val minDistance = with(density) { MIN_LABEL_DISTANCE.toPx() }
        val readable = LABEL_STEPS.dropWhile { it * scale < minDistance }
        val usual = readable.first { it >= USUAL_STEP }
        val steps = readable.takeWhile { it <= usual }.toList()
        return steps.lastOrNull(::hasEnoughLabels) ?: steps.first()
    }

    private fun hasEnoughLabels(step: Int): Boolean {
        val (left, top) = bounds.firstPoint
        val (right, bottom) = bounds.secondPoint
        return multiplesOf(step, left, right).size >= MIN_LABELS && multiplesOf(step, bottom, top).size >= MIN_LABELS
    }

    private fun fit(size: Size): Viewport {
        val margin = with(density) { maxOf(MIN_MARGIN.toPx(), size.minDimension * MARGIN_SHARE) }
        val (left, top) = bounds.firstPoint
        val (right, bottom) = bounds.secondPoint
        // A single wall has no width or no height
        val scale = min(
            (size.width - 2 * margin).coerceAtLeast(1f) / (right - left).coerceAtLeast(1.0).toFloat(),
            (size.height - 2 * margin).coerceAtLeast(1f) / (top - bottom).coerceAtLeast(1.0).toFloat(),
        )
        return Viewport.centeredAt(Point((left + right) / 2, (top + bottom) / 2), size, scale)
    }

    private fun getGrid(size: Size, viewport: Viewport, step: Double) = Path().apply {
        val start = viewport.toWorld(Offset(0f, size.height))
        val end = viewport.toWorld(Offset(size.width, 0f))
        multiplesOf(1, start.x / step, end.x / step).forEach {
            val x = viewport.toScreen(Point(it * step, 0.0)).x
            moveTo(x, 0f)
            lineTo(x, size.height)
        }
        multiplesOf(1, start.y / step, end.y / step).forEach {
            val y = viewport.toScreen(Point(0.0, it * step)).y
            moveTo(0f, y)
            lineTo(size.width, y)
        }
    }

    /** X values are under the walls, Y values are to the left of them. */
    private fun getLabels(size: Size, viewport: Viewport, step: Int): List<MapLabel> {
        val gap = with(density) { LABEL_GAP.toPx() }
        val corner = viewport.toScreen(Point(bounds.firstPoint.x, bounds.secondPoint.y))
        val right = viewport.toWorld(Offset(size.width, 0f)).x
        val left = viewport.toWorld(Offset.Zero).x
        val alongX = multiplesOf(step, left, right).map {
            val text = measure("$it")
            MapLabel(text, Offset(viewport.toScreen(Point(it, 0)).x - text.size.width / 2f, corner.y + gap))
        }
        val alongY = multiplesOf(step, bounds.secondPoint.y, bounds.firstPoint.y).map {
            val text = measure("$it")
            val y = viewport.toScreen(Point(0, it)).y
            MapLabel(text, Offset(corner.x - gap - text.size.width, y - text.size.height / 2f))
        }
        // A label at the edge of the map would be cut off
        return (alongX + alongY).filter { it.bounds.left >= 0 && it.bounds.right <= size.width }
    }

    private fun multiplesOf(step: Int, from: Double, to: Double): List<Int> =
        (ceil(from / step).toInt()..floor(to / step).toInt()).map { it * step }
}
