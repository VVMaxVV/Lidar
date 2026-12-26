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

    /** The goal on the map now. */
    private var shown: Point? = null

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

    /** Follows the [goal] of the robot. A cleared one leaves the fields, but numbers typed since then stay. */
    fun follow(goal: Point?) {
        val cleared = shown.takeIf { goal == null }
        shown = goal
        if (cleared == null || cleared.x != x.toDoubleOrNull() || cleared.y != y.toDoubleOrNull()) return
        x = ""
        y = ""
        isWrong = false
    }

    private fun String.onlyNumber() = filter { it.isDigit() || it == '-' }
}
