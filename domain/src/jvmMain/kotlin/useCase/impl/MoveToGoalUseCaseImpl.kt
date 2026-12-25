package useCase.impl
import kotlin.math.abs

import exception.CurrentPositionNotDefinedException
import exception.GoalPointNotDefinedException
import exception.PathNotExistException
import kotlinx.coroutines.delay
import model.Position
import model.sealedClass.Movements
import repository.CurrentPositionRepository
import repository.GoalPointRepository
import useCase.GetPathUseCase
import useCase.IsMovePossibleUseCase
import useCase.MoveToGoalUseCase
import useCase.MoveUseCase

private const val STEP_DELAY_MS = 100L
private const val STEP_THRESHOLD = 0.9f
private const val ROTATION_STEP = 10f
private const val ANGLE_TOLERANCE = 0.5f

internal class MoveToGoalUseCaseImpl(
    private val currentPositionRepository: CurrentPositionRepository,
    private val getPathUseCase: GetPathUseCase,
    private val goalPointRepository: GoalPointRepository,
    private val isMovePossibleUseCase: IsMovePossibleUseCase,
    private val moveUseCase: MoveUseCase
) : MoveToGoalUseCase {
    override suspend fun execute() {
        currentPosition()
        val goal = goalPointRepository.getGoalPoint().value ?: throw GoalPointNotDefinedException()
        while (currentPosition().currentCoordinates.getDistance(goal) > 1) {
            val path = getPathUseCase.execute(currentPosition().currentCoordinates, goal)
            if (path.size < 2) throw PathNotExistException()
            // The direction comes from two neighbouring path points, not from the robot position:
            // that one is fractional and may be less than a step away from the next point.
            for ((from, point) in path.zipWithNext()) {
                val dx = point.x.toFloat() - from.x.toFloat()
                val dy = point.y.toFloat() - from.y.toFloat()
                when {
                    dy >= STEP_THRESHOLD -> rotateUntil(0f)
                    dx <= -STEP_THRESHOLD -> rotateUntil(90f)
                    dy <= -STEP_THRESHOLD -> rotateUntil(180f)
                    dx >= STEP_THRESHOLD -> rotateUntil(270f)
                }
                if (!isMovePossibleUseCase.execute(point)) break
                moveUseCase.execute(Movements.MoveForward)
                delay(STEP_DELAY_MS)
            }
            // Always suspend before replanning, so that the loop can be cancelled.
            delay(STEP_DELAY_MS)
        }
    }

    private suspend fun rotateUntil(target: Float) {
        while (true) {
            val position = currentPosition()
            val heading = position.currentTiltAngle.getAngleOnXPlane.toFloat()
            // Shortest signed turn, in -180..180
            val turn = ((target - heading) % 360 + 540) % 360 - 180
            if (abs(turn) < ANGLE_TOLERANCE) return
            currentPositionRepository.setCurrentPosition(
                position.rotateOnXPlane(turn.coerceIn(-ROTATION_STEP, ROTATION_STEP))
            )
            delay(STEP_DELAY_MS)
        }
    }

    private fun currentPosition() =
        currentPositionRepository.getCurrentPosition().value ?: throw CurrentPositionNotDefinedException()
}
