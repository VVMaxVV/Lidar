package useCase

import model.Position

/** Puts the robot somewhere and scans from there. Every movement of the robot goes through it. */
interface SetCurrentPositionUseCase {
    suspend fun execute(currentPosition: Position)
}
