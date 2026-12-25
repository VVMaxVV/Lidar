package useCase.impl

import exception.CurrentPositionNotDefinedException
import model.Position
import model.sealedClass.Movements
import repository.CurrentPositionRepository
import repository.TrajectoryRepository
import useCase.IsMovePossibleUseCase
import useCase.MoveUseCase

private const val STEP = 1.0
private const val ROTATION_STEP = 5.0

internal class MoveUseCaseImpl(
    private val currentPositionRepository: CurrentPositionRepository,
    private val isMovePossibleUseCase: IsMovePossibleUseCase,
    private val trajectoryRepository: TrajectoryRepository,
) : MoveUseCase {
    override suspend fun execute(movements: Movements) {
        val position = currentPosition()
        val right = position.currentTiltAngle.degrees
        val forward = right + 90
        when (movements) {
            Movements.MoveLeft -> step(position, -STEP, right)
            Movements.MoveRight -> step(position, STEP, right)
            Movements.MoveForward -> step(position, STEP, forward)
            Movements.MoveBackward -> step(position, -STEP, forward)
            Movements.RotateClockwise -> rotate(position, -ROTATION_STEP)
            Movements.RotateCounterclockwise -> rotate(position, ROTATION_STEP)
        }
        trajectoryRepository.addPoint(currentPosition().currentCoordinates)
    }

    private suspend fun step(position: Position, distance: Double, direction: Double) {
        val destination = position.currentCoordinates.atDistance(distance, direction)
        if (isMovePossibleUseCase.execute(destination)) {
            currentPositionRepository.setCurrentPosition(position.movedTo(destination))
        }
    }

    private suspend fun rotate(position: Position, degrees: Double) =
        currentPositionRepository.setCurrentPosition(position.rotatedBy(degrees))

    private fun currentPosition() =
        currentPositionRepository.getCurrentPosition().value ?: throw CurrentPositionNotDefinedException()
}
