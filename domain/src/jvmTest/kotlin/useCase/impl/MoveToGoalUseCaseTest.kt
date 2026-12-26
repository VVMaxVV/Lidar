package useCase.impl

import exception.PathNotExistException
import exception.RobotStuckException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import kotlinx.coroutines.withContext
import model.Line
import model.PathAlgorithm
import model.Point
import model.Position
import model.Robot
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import repository.PathRepository
import service.CollisionDetector
import service.SimulationLoop
import service.Steering
import useCase.GetPathUseCase
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** The autopilot over a map without detections, in virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class MoveToGoalUseCaseTest {
    private var searches = 0
    private val planned = FakePlannedPath()

    private fun TestScope.moveToGoal(
        positions: FakePositions,
        goal: Point,
        walls: List<Line> = emptyList(),
        planningTime: () -> Duration = { Duration.ZERO },
        map: PathRepository = EmptyMap(),
        path: (Point) -> List<Point>,
    ): MoveToGoalUseCaseImpl {
        val lidar = FakeLidar()
        val scan = FakeScan(positions, lidar)
        val detector = CollisionDetector(FakeWalls(walls))
        val getPath = object : GetPathUseCase {
            override suspend fun execute(start: Position, goal: Point): List<Point> {
                searches++
                // Like the real search, it is not interrupted
                withContext(NonCancellable) { delay(planningTime()) }
                currentCoroutineContext().ensureActive()
                return path(start.currentCoordinates)
            }
        }
        return MoveToGoalUseCaseImpl(
            positions,
            FakeGoals(goal),
            map,
            planned,
            getPath,
            IsMovePossibleUseCaseImpl(positions, detector),
            MoveUseCaseImpl(positions, lidar, map, FakeTrajectory(), detector, scan),
            Steering(map),
            SimulationLoop(testTimeSource, positions, lidar, scan),
        )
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
    fun `GIVEN fractional position near the goal THEN it turns towards the next path point`() = runTest {
        val positions = FakePositions(Position(Point(-4.35, 1.97), TiltAngle.ofDegrees(90.0)))

        // Like the real search, it starts from the nearest cell: first along y, then along x
        moveToGoal(positions, Point(-5, 0)) { start ->
            val x = start.x.roundToInt()
            val y = start.y.roundToInt()
            val alongY = if (0 >= y) y..0 else y downTo 0
            val alongX = if (-5 >= x) x..-5 else x downTo -5
            alongY.map { Point(x, it) } + alongX.drop(1).map { Point(it, 0) }
        }.execute()

        assertEquals(Point(-5, 0), positions.state.value!!.currentCoordinates)
    }

    @Test
    fun `GIVEN heading not divisible by the rotation step WHEN moving to goal THEN the goal is reached`() = runTest {
        val positions = FakePositions(Position(Point(0, 0), TiltAngle.ofDegrees(5.0)))

        moveToGoal(positions, Point(-20, 0)) { listOf(it, Point(-10, 0), Point(-20, 0)) }.execute()

        assertEquals(Point(-20, 0), positions.state.value!!.currentCoordinates)
        // It has turned while driving, so it comes a little from the side
        assertEquals(90.0, positions.state.value!!.currentTiltAngle.degrees, 5.0)
    }

    @Test
    fun `GIVEN wall that the map never learns THEN the robot gives up`() {
        val positions = FakePositions(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
        val wall = Line(Point(-5, 5), Point(5, 5))

        assertThrows(RobotStuckException::class.java) {
            runTest { moveToGoal(positions, Point(0, 10), listOf(wall)) { listOf(Point(0, 10)) }.execute() }
        }

        assertEquals(5, searches)
        assertTrue(positions.state.value!!.currentCoordinates.y < 5)
    }

    @Test
    fun `GIVEN paths that never let the robot go THEN it gives up`() {
        val goal = Point(0, 10)
        // Too narrow to turn while driving, and no path stays clear
        val map = object : PathRepository by EmptyMap() {
            override fun isWayClear(from: Point, to: Point) = false
            override fun getClearance(from: Point, to: Point) =
                if (from == to) Double.POSITIVE_INFINITY else Robot.RADIUS
        }
        val positions = FakePositions(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))

        assertThrows(RobotStuckException::class.java) {
            runTest {
                // Once to the left and once to the right
                moveToGoal(positions, goal, map = map) { listOf(Point(if (searches % 2 == 0) 5 else -5, 0), goal) }
                    .execute()
            }
        }

        assertEquals(100, searches)
        assertEquals(Point(0, 0), positions.state.value!!.currentCoordinates)
    }

    @Test
    fun `GIVEN obstacle seen behind the next corner THEN the path is planned again long before the corner`() = runTest {
        val corner = Point(0, 20)
        val goal = Point(10, 20)
        var isSeen = false
        val map = object : PathRepository by EmptyMap() {
            override fun isWayClear(from: Point, to: Point) = to != goal
            override fun getClearance(from: Point, to: Point) =
                if (isSeen && from == corner && to == goal) 0.0 else Double.POSITIVE_INFINITY
        }
        val positions = FakePositions(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
        val drive = moveToGoal(positions, goal, map = map) { listOf(if (isSeen) Point(5, 10) else corner, goal) }

        val job = launch { drive.execute() }
        delay(300.milliseconds)
        assertEquals(1, searches)
        isSeen = true
        delay(20.milliseconds)

        assertEquals(2, searches)
        assertTrue(positions.state.value!!.currentCoordinates.y < 5)
        // The new path stays clear and is kept
        job.join()
        assertEquals(2, searches)
        assertEquals(goal, positions.state.value!!.currentCoordinates)
        val shown = listOf(listOf(corner, goal), listOf(Point(5, 10), goal), listOf(goal), emptyList())
        assertEquals(shown, planned.shown)
    }

    @Test
    fun `GIVEN slow search THEN the robot does not jump after it`() = runTest {
        val start = Position(Point(0, 0), TiltAngle.ofDegrees(0.0))
        val positions = FakePositions(start)
        val drive = moveToGoal(positions, Point(0, 10), planningTime = { 2.seconds }) { listOf(Point(0, 10)) }

        val job = launch { drive.execute() }
        delay(2.seconds + 80.milliseconds)

        assertTrue(positions.state.value!!.currentCoordinates.y in 0.1..1.5)
        job.cancel()
    }

    @Test
    fun `GIVEN another algorithm is selected during a search THEN only the path of the new one is used`() = runTest {
        val goal = Point(0, 10)
        for (oldPath in listOf(emptyList(), listOf(Point(5, 0), goal))) {
            searches = 0
            planned.shown.clear()
            val map = EmptyMap()
            val positions = FakePositions(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
            val drive = moveToGoal(positions, goal, planningTime = { 1.seconds }, map = map) {
                if (searches == 1) oldPath else listOf(goal)
            }
            val job = launch { drive.execute() }
            delay(0.5.seconds)

            SetPathAlgorithmUseCaseImpl(map, planned).execute(PathAlgorithm.D_STAR_LITE)
            job.join()

            assertEquals(2, searches)
            assertEquals(listOf(listOf(goal), emptyList()), planned.shown)
            assertEquals(goal, positions.state.value!!.currentCoordinates)
        }
    }

    @Test
    fun `GIVEN the algorithm is changed there and back during a search THEN its path is not used`() = runTest {
        val goal = Point(0, 10)
        val map = EmptyMap()
        val positions = FakePositions(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
        val drive = moveToGoal(positions, goal, planningTime = { 1.seconds }, map = map) {
            if (searches == 1) listOf(Point(5, 0), goal) else listOf(goal)
        }
        val select = SetPathAlgorithmUseCaseImpl(map, planned)
        val job = launch { drive.execute() }

        delay(0.3.seconds)
        select.execute(PathAlgorithm.D_STAR_LITE)
        delay(0.3.seconds)
        select.execute(PathAlgorithm.A_STAR)
        job.join()

        assertEquals(2, searches)
        assertEquals(listOf(listOf(goal), emptyList()), planned.shown)
    }

    /** The robot sees the goal only from the corner, so it has to go there first. */
    private fun mapWithCorner(goal: Point) = object : PathRepository by EmptyMap() {
        override fun isWayClear(from: Point, to: Point) = to != goal
    }

    @Test
    fun `GIVEN path with a corner THEN it is shown, gets shorter behind the corner and is gone at the goal`() =
        runTest {
            val corner = Point(0, 10)
            val goal = Point(10, 10)
            val positions = FakePositions(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))

            moveToGoal(positions, goal, map = mapWithCorner(goal)) { listOf(corner, goal) }.execute()

            assertEquals(listOf(listOf(corner, goal), listOf(goal), emptyList()), planned.shown)
        }

    @Test
    fun `GIVEN cancelled drive THEN its path is gone`() = runTest {
        val goal = Point(0, 10)
        val positions = FakePositions(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
        val drive = moveToGoal(positions, goal) { listOf(goal) }
        val job = launch { drive.execute() }
        delay(300.milliseconds)
        assertEquals(listOf(goal), planned.state.value)

        job.cancel()
        job.join()

        assertEquals(listOf(listOf(goal), emptyList()), planned.shown)
    }

    @Test
    fun `GIVEN drive that fails on the way THEN its path is gone`() {
        val goal = Point(0, 10)
        val wall = Line(Point(-5, 5), Point(5, 5))
        val failures = mapOf(
            RobotStuckException::class.java to listOf(goal),
            PathNotExistException::class.java to emptyList(),
        )
        failures.forEach { (failure, secondPath) ->
            searches = 0
            planned.shown.clear()
            val positions = FakePositions(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))

            assertThrows(failure) {
                runTest {
                    moveToGoal(positions, goal, listOf(wall)) { if (searches == 1) listOf(goal) else secondPath }
                        .execute()
                }
            }

            assertEquals(listOf(listOf(goal), emptyList()), planned.shown)
        }
    }

    @Test
    fun `GIVEN cancelled drive that ends late THEN the path of the next one stays`() = runTest {
        val goal = Point(0, 20)
        val positions = FakePositions(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
        val drive = moveToGoal(positions, goal, planningTime = { if (searches == 1) 1.seconds else Duration.ZERO }) {
            listOf(goal)
        }
        val first = launch { drive.execute() }
        delay(100.milliseconds)
        first.cancel()
        val second = launch { drive.execute() }
        delay(100.milliseconds)
        assertTrue(!first.isCompleted)
        assertEquals(listOf(goal), planned.state.value)

        first.join()

        assertTrue(second.isActive)
        assertEquals(listOf(goal), planned.state.value)
        second.join()
        assertEquals(listOf(listOf(goal), emptyList()), planned.shown)
    }

    @Test
    fun `GIVEN drive cancelled while it plans again THEN its path is gone while the next one searches`() = runTest {
        val corner = Point(0, 20)
        val goal = Point(10, 20)
        var isSeen = false
        val map = object : PathRepository by EmptyMap() {
            override fun isWayClear(from: Point, to: Point) = to != goal
            override fun getClearance(from: Point, to: Point) =
                if (isSeen && from == corner && to == goal) 0.0 else Double.POSITIVE_INFINITY
        }
        val positions = FakePositions(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
        val planningTime = { if (searches == 1) Duration.ZERO else 1.seconds }
        val drive = moveToGoal(positions, goal, planningTime = planningTime, map = map) { listOf(corner, goal) }
        val first = launch { drive.execute() }
        delay(300.milliseconds)
        isSeen = true
        delay(20.milliseconds)
        assertEquals(2, searches)
        assertEquals(listOf(corner, goal), planned.state.value)

        first.cancel()
        val second = launch { drive.execute() }
        delay(100.milliseconds)

        // Both are searching now
        assertTrue(!first.isCompleted)
        assertEquals(3, searches)
        assertEquals(emptyList<Point>(), planned.state.value)
        first.join()
        assertTrue(second.isActive)
        assertEquals(emptyList<Point>(), planned.state.value)
        second.cancel()
    }
}
