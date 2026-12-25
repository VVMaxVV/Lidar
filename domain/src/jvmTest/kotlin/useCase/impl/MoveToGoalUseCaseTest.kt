package useCase.impl

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import model.Point
import model.Position
import model.TiltAngle
import model.sealedClass.Movements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import repository.CurrentPositionRepository
import repository.GoalPointRepository
import useCase.GetPathUseCase
import useCase.IsMovePossibleUseCase
import useCase.MoveUseCase
import useCase.SetCurrentPositionUseCase
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal class MoveToGoalUseCaseTest {
    private fun setPositionIn(positions: CurrentPositionRepository) = object : SetCurrentPositionUseCase {
        override suspend fun execute(currentPosition: Position) = positions.setCurrentPosition(currentPosition)
    }

    @Test
    fun `GIVEN position WHEN rotated THEN the old position is not changed`() {
        val position = Position(Point(0, 0), TiltAngle.ofDegrees(0.0))

        val changed = position.rotatedBy(5.0).movedTo(Point(1, 2))

        assertEquals(0.0, position.currentTiltAngle.degrees, 0.0)
        assertEquals(Point(0, 0), position.currentCoordinates)
        assertEquals(5.0, changed.currentTiltAngle.degrees, 0.0)
    }

    @Test
    fun `GIVEN fractional position near the goal THEN it turns towards the next path point`() {
        val positions = object : CurrentPositionRepository {
            val state = MutableStateFlow<Position?>(Position(Point(-4.35, 1.97), TiltAngle.ofDegrees(90.0)))
            override fun setCurrentPosition(position: Position) {
                state.value = position
            }
            override fun getCurrentPosition() = state
        }
        val goals = object : GoalPointRepository {
            val state = MutableStateFlow<Point?>(Point(-5, 0))
            override fun setGoalPoint(goal: Point) {
                state.value = goal
            }
            override fun getGoalPoint() = state
            override fun clearGoalPoint() = Unit
        }
        // Like the real search, it starts from the nearest cell: first along y, then along x
        val path = object : GetPathUseCase {
            override suspend fun execute(start: Point, goal: Point): List<Point> {
                val x = start.x.roundToInt()
                val y = start.y.roundToInt()
                val goalX = goal.x.toInt()
                val goalY = goal.y.toInt()
                val alongY = if (goalY >= y) y..goalY else y downTo goalY
                val alongX = if (goalX >= x) x..goalX else x downTo goalX
                return alongY.map { Point(x, it) } + alongX.drop(1).map { Point(it, goalY) }
            }
        }
        val canMove = object : IsMovePossibleUseCase {
            override suspend fun execute(destination: Point) = true
        }
        // One step forward in the direction of the heading
        val move = object : MoveUseCase {
            override suspend fun execute(movements: Movements) {
                val position = positions.state.value!!
                val angle = Math.toRadians(90 + position.currentTiltAngle.degrees)
                val next = position.currentCoordinates.movedBy(cos(angle), sin(angle))
                positions.setCurrentPosition(position.movedTo(next))
            }
        }

        runBlocking {
            withTimeout(10_000) {
                MoveToGoalUseCaseImpl(positions, path, goals, canMove, setPositionIn(positions), move).execute()
            }
        }

        assertTrue(positions.state.value!!.currentCoordinates.getDistance(Point(-5, 0)) <= 1)
    }

    @Test
    fun `GIVEN heading not divisible by the rotation step WHEN moving to goal THEN the goal is reached`() {
        val positions = object : CurrentPositionRepository {
            val state = MutableStateFlow<Position?>(Position(Point(0, 0), TiltAngle.ofDegrees(5.0)))
            override fun setCurrentPosition(position: Position) {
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
            override fun clearGoalPoint() = Unit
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
                val next = position.currentCoordinates.movedBy(-1.0, 0.0)
                positions.setCurrentPosition(position.movedTo(next))
            }
        }

        runBlocking {
            withTimeout(10_000) {
                MoveToGoalUseCaseImpl(positions, path, goals, canMove, setPositionIn(positions), move).execute()
            }
        }

        assertEquals(90.0, positions.state.value!!.currentTiltAngle.degrees, 0.5)
    }
}
