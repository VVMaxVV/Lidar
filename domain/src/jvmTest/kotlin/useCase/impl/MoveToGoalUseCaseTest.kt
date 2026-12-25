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
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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
    fun `GIVEN fractional position near the goal THEN it turns towards the next path point`() {
        val positions = object : CurrentPositionRepository {
            val state = MutableStateFlow<Position?>(Position(Point(-4.35f, 1.97f), TiltAngle(90)))
            override suspend fun setCurrentPosition(position: Position) {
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
        }
        // Like the real search, it starts from the nearest cell: first along y, then along x
        val path = object : GetPathUseCase {
            override suspend fun execute(start: Point, goal: Point): List<Point> {
                val x = start.x.toFloat().roundToInt()
                val y = start.y.toFloat().roundToInt()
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
                val angle = Math.toRadians(90 + position.currentTiltAngle.getAngleOnXPlane.toDouble())
                val next = Point(
                    position.currentCoordinates.x.toDouble() + cos(angle),
                    position.currentCoordinates.y.toDouble() + sin(angle),
                )
                positions.setCurrentPosition(position.setCoordinate(next))
            }
        }

        runBlocking {
            withTimeout(10_000) {
                MoveToGoalUseCaseImpl(positions, path, goals, canMove, move).execute()
            }
        }

        assertTrue(positions.state.value!!.currentCoordinates.getDistance(Point(-5, 0)) <= 1)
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
