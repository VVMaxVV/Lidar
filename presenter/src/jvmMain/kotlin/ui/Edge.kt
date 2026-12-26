package ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal enum class Edge { TOP, BOTTOM, START, END }

/** A thin line inside one edge, between two parts of the window. */
internal fun Modifier.edgeLine(edge: Edge, color: Color) = drawWithContent {
    drawContent()
    val width = 1.dp.toPx()
    val near = width / 2
    val (from, to) = when (edge) {
        Edge.TOP -> Offset(0f, near) to Offset(size.width, near)
        Edge.BOTTOM -> Offset(0f, size.height - near) to Offset(size.width, size.height - near)
        Edge.START -> Offset(near, 0f) to Offset(near, size.height)
        Edge.END -> Offset(size.width - near, 0f) to Offset(size.width - near, size.height)
    }
    drawLine(color, from, to, width)
}
