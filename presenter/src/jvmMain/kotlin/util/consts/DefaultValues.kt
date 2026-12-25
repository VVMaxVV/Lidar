package util.consts

import androidx.compose.ui.graphics.Color

internal class DefaultValues {
    companion object {
        const val DEFAULT_NUMBER_OF_SECTORS = 16
        const val DEFAULT_HORIZONTAL_FOV = 48
        const val DEFAULT_APPARENT_RAY_LENGTH = 45
        const val DEFAULT_MEASURE_RAY_LENGTH = 50
        const val COLLISION_LINE_WIDTH = 4f
        const val NUM_VERTICAL_SCALE_LINES = 10
        const val NUM_HORIZONTAL_SCALE_LINES = 5
        val raysColor = Color.White
        val collisionPointsColor = Color.Green
    }
}
