package factory

import model.TiltAngle
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A turn by 90 degrees costs as much as this many steps.
 *
 * Measured on random drives, although the driven way is smoothed: trips take the same time with 7 and more,
 * and up to 2% longer with less.
 */
internal const val TURN_COST = 9

/** The heading of the robot in quarter turns. */
internal const val HEADINGS = 4
internal const val UP = 0
internal const val LEFT = 1
internal const val DOWN = 2
internal const val RIGHT = 3
internal val STEP_X = intArrayOf(0, -1, 0, 1)
internal val STEP_Y = intArrayOf(1, 0, -1, 0)

internal fun quarterTurns(from: Int, to: Int): Int {
    val turns = abs(from - to)
    return if (turns == 3) 1 else turns
}

/** What it costs to turn from any [heading] to one of the four. */
internal fun turnCost(heading: TiltAngle, direction: Int): Int {
    val degrees = abs(heading.degrees - direction * 90)
    return (minOf(degrees, 360 - degrees) / 90 * TURN_COST).roundToInt()
}
