package useCase

import model.Motion

/** Drives the robot in real time. */
interface DriveUseCase {
    /** @param motion what to do now, asked before every step; null ends the drive */
    suspend fun execute(motion: () -> Motion?)
}
