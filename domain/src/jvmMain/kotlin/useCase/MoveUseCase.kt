package useCase

import model.Motion
import model.MoveResult
import kotlin.time.Duration

/**
 * Moves the robot for a short time, up to the first wall. Every movement of the robot goes through it.
 *
 * The lidar scans only after some distance or turn. A touched wall is remembered like a detection.
 */
interface MoveUseCase {
    suspend fun execute(motion: Motion, elapsed: Duration): MoveResult
}
