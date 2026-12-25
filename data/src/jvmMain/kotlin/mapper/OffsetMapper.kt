package mapper

import androidx.compose.ui.geometry.Offset
import model.Point

internal class OffsetMapper {
    fun toPoint(offset: Offset): Point = Point(offset.x, offset.y)
}
