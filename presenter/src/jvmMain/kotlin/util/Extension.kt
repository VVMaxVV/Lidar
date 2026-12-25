package util

import androidx.compose.ui.geometry.Offset

internal fun Offset.scale(scaleX: Float = 1f, scaleY: Float = 1f) = Offset(x * scaleX, y * scaleY)

internal fun Offset.move(offsetX: Float = 0f, offsetY: Float = 0f) = Offset(x + offsetX, y + offsetY)
