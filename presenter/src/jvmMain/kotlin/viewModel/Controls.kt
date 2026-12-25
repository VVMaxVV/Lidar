package viewModel

import model.Motion
import model.sealedClass.Movements
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** A shorter tap counts as this long, so that it always moves the robot. */
private val MIN_HOLD = 50.milliseconds

/** The controls that are held down now. */
internal class Controls(private val timeSource: TimeSource) {
    private class Hold(val since: TimeMark, var isReleased: Boolean = false, var isUsed: Boolean = false)

    private val holds = mutableMapOf<Movements, Hold>()

    fun press(movement: Movements) {
        // A new press after a release is a new tap with its own shortest time
        if (holds[movement]?.isReleased != false) holds[movement] = Hold(timeSource.markNow())
    }

    fun release(movement: Movements) {
        holds[movement]?.isReleased = true
    }

    fun releaseAll() = holds.clear()

    /** Everything held together, opposite controls cancel each other; null if nothing is held. */
    fun getMotion(): Motion? {
        // A tap that is already over is still used once: the robot may have been late to look at it.
        holds.values.removeAll { it.isReleased && it.isUsed && it.since.elapsedNow() >= MIN_HOLD }
        if (holds.isEmpty()) return null
        holds.values.forEach { it.isUsed = true }
        return Motion(
            forward = getShare(Movements.MoveForward, Movements.MoveBackward),
            left = getShare(Movements.MoveLeft, Movements.MoveRight),
            turn = getShare(Movements.RotateCounterclockwise, Movements.RotateClockwise),
        )
    }

    private fun getShare(positive: Movements, negative: Movements) =
        (if (positive in holds) 1.0 else 0.0) - (if (negative in holds) 1.0 else 0.0)
}
