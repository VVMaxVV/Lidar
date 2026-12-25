package useCase

import model.Position

/** Puts the robot somewhere and scans from there. */
interface SetCurrentPositionUseCase {
    suspend fun execute(currentPosition: Position)
}
