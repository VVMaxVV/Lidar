package service

import kotlinx.coroutines.delay
import repository.CurrentPositionRepository
import repository.LidarDataRepository
import useCase.ScanUseCase
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** About 60 steps a second. */
private val STEP = 16.milliseconds
private val MIN_PAUSE = 1.milliseconds

/** After a longer pause the robot loses time and does not jump. */
private val MAX_STEP = 50.milliseconds

/** Runs a movement in real time. It exists only while the robot is driven. */
internal class SimulationLoop(
    private val timeSource: TimeSource,
    private val currentPositionRepository: CurrentPositionRepository,
    private val lidarDataRepository: LidarDataRepository,
    private val scanUseCase: ScanUseCase,
) {
    /** Calls [step] with the time passed since the last call until it returns false. */
    suspend fun run(step: suspend (elapsed: Duration) -> Boolean) {
        try {
            var last = timeSource.markNow()
            var pause = STEP
            do {
                delay(pause)
                val elapsed = last.elapsedNow()
                last = timeSource.markNow()
                // The system wakes up late, so the next pause is shorter. It is never left out: a drive is cancelled there.
                pause = (STEP - (elapsed - pause)).coerceIn(MIN_PAUSE, STEP)
            } while (step(minOf(elapsed, MAX_STEP)))
        } finally {
            // However the movement ends, the last scan is made where the robot stands.
            val position = currentPositionRepository.getCurrentPosition().value
            if (lidarDataRepository.getScanResult().value.position != position) scanUseCase.execute()
        }
    }
}
