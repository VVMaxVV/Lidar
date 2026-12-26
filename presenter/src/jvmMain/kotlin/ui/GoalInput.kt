package ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import model.Point
import viewModel.SimulatorViewModel
import kotlin.math.roundToInt

/** The goal as it is typed. It lives longer than its fields: the panel can be closed and the map can fill it. */
@Stable
internal class GoalInput(private val viewModel: SimulatorViewModel) {
    var x by mutableStateOf("")
        private set
    var y by mutableStateOf("")
        private set

    /** The last try to set this goal has failed. */
    var isWrong by mutableStateOf(false)
        private set

    fun typeX(text: String) {
        x = text.onlyNumber()
        isWrong = false
    }

    fun typeY(text: String) {
        y = text.onlyNumber()
        isWrong = false
    }

    fun apply() {
        isWrong = !viewModel.setGoal(x, y)
    }

    /** The goal is at the whole coordinates nearest to [point]. */
    fun pick(point: Point) {
        x = point.x.roundToInt().toString()
        y = point.y.roundToInt().toString()
        apply()
    }

    private fun String.onlyNumber() = filter { it.isDigit() || it == '-' }
}
