package useCase.impl

import exception.CurrentPositionNotDefinedException
import exception.GoalPointNotDefinedException
import exception.PathNotExistException
import kotlinx.coroutines.delay
import model.sealedClass.Movements
import repository.CurrentPositionRepository
import repository.GoalPointRepository
import useCase.GetPathUseCase
import useCase.IsMovePossibleUseCase
import useCase.MoveToGoalUseCase
import useCase.MoveUseCase
import useCase.SetCurrentPositionUseCase
import util.COORDINATE_TOLERANCE
import kotlin.math.abs

private const val STEP_DELAY_MS = 100L
private const val STEP_THRESHOLD = 0.9
private const val ROTATION_STEP = 10.0
private const val ANGLE_TOLERANCE = 0.5

internal class MoveToGoalUseCaseImpl(
    private val currentPositionRepository: CurrentPositionRepository,
    private val getPathUseCase: GetPathUseCase,
    private val goalPointRepository: GoalPointRepository,
    private val isMovePossibleUseCase: IsMovePossibleUseCase,
    private val setCurrentPositionUseCase: SetCurrentPositionUseCase,
    private val moveUseCase: MoveUseCase,
) : MoveToGoalUseCase {
    override suspend fun execute() {
        currentPosition()
        val goal = goalPointRepository.getGoalPoint().value ?: throw GoalPointNotDefinedException()
        while (currentPosition().currentCoordinates.getDistance(goal) > 1 + COORDINATE_TOLERANCE) {
            val path = getPathUseCase.execute(currentPosition().currentCoordinates, goal)
            if (path.size < 2) throw PathNotExistException()
            // The direction comes from two neighbouring path points, not from the robot position:
            // that one is fractional and may be less than a step away from the next point.
            for ((from, point) in path.zipWithNext()) {
                val dx = point.x - from.x
                val dy = point.y - from.y
                when {
                    dy >= STEP_THRESHOLD -> rotateUntil(0.0)
                    dx <= -STEP_THRESHOLD -> rotateUntil(90.0)
                    dy <= -STEP_THRESHOLD -> rotateUntil(180.0)
                    dx >= STEP_THRESHOLD -> rotateUntil(270.0)
                }
                if (!isMovePossibleUseCase.execute(point)) break
                moveUseCase.execute(Movements.MoveForward)
                delay(STEP_DELAY_MS)
            }
            // Always suspend before replanning, so that the loop can be cancelled.
            delay(STEP_DELAY_MS)
        }
    }

    private suspend fun rotateUntil(target: Double) {
        while (true) {
            val position = currentPosition()
            val heading = position.currentTiltAngle.degrees
            // Shortest signed turn, in -180..180
            val turn = ((target - heading) % 360 + 540) % 360 - 180
            if (abs(turn) < ANGLE_TOLERANCE) return
            setCurrentPositionUseCase.execute(
                position.rotatedBy(turn.coerceIn(-ROTATION_STEP, ROTATION_STEP)),
            )
            delay(STEP_DELAY_MS)
        }
    }

    private fun currentPosition() =
        currentPositionRepository.getCurrentPosition().value ?: throw CurrentPositionNotDefinedException()
}
