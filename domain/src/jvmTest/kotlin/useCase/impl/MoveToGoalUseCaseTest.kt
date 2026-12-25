package useCase.impl

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import model.Point
import model.Position
import model.TiltAngle
import model.sealedClass.Movements
import org.junit.Assert.assertEquals
import org.junit.Test
import repository.CurrentPositionRepository
import repository.GoalPointRepository
import useCase.GetPathUseCase
import useCase.IsMovePossibleUseCase
import useCase.MoveUseCase

internal class MoveToGoalUseCaseTest {
    @Test
    fun `GIVEN position WHEN rotated THEN the old position is not changed`() {
        val position = Position(Point(0f, 0f), TiltAngle(0))

        val changed = position.rotateOnXPlane(5f).setCoordinate(Point(1f, 2f))

        assertEquals(0f, position.currentTiltAngle.getAngleOnXPlane.toFloat(), 0f)
        assertEquals(Point(0f, 0f), position.currentCoordinates)
        assertEquals(5f, changed.currentTiltAngle.getAngleOnXPlane.toFloat(), 0f)
    }

    @Test
    fun `GIVEN heading not divisible by the rotation step WHEN moving to goal THEN the goal is reached`() {
        val positions = object : CurrentPositionRepository {
            val state = MutableStateFlow<Position?>(Position(Point(0f, 0f), TiltAngle(5)))
            override suspend fun setCurrentPosition(position: Position) {
                state.value = position
            }
            override fun getCurrentPosition() = state
        }
        val goals = object : GoalPointRepository {
            val state = MutableStateFlow<Point?>(Point(-2, 0))
            override fun setGoalPoint(goal: Point) {
                state.value = goal
            }
            override fun getGoalPoint() = state
        }
        val path = object : GetPathUseCase {
            override suspend fun execute(start: Point, goal: Point) = listOf(start, Point(-1, 0), Point(-2, 0))
        }
        val canMove = object : IsMovePossibleUseCase {
            override suspend fun execute(destination: Point) = true
        }
        val move = object : MoveUseCase {
            override suspend fun execute(movements: Movements) {
                val position = positions.state.value!!
                val next = Point(position.currentCoordinates.x.toFloat() - 1, 0f)
                positions.setCurrentPosition(position.setCoordinate(next))
            }
        }

        runBlocking {
            withTimeout(10_000) {
                MoveToGoalUseCaseImpl(positions, path, goals, canMove, move).execute()
            }
        }

        assertEquals(90f, positions.state.value!!.currentTiltAngle.getAngleOnXPlane.toFloat(), 0.5f)
    }
}
