package useCase

import model.Point

/** Whether the robot can go straight from where it is to the destination, with its size and at any distance. */
interface IsMovePossibleUseCase {
    suspend fun execute(destination: Point): Boolean
}
