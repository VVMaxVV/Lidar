package viewModel

import OnlyAStar
import di.dataModule
import di.domainModule
import di.presenterModule
import exception.CurrentPositionNotDefinedException
import exception.GoalPointNotDefinedException
import exception.GoalTooFarException
import exception.PathNotExistException
import exception.RobotStuckException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.withContext
import model.LidarConfiguration
import model.Line
import model.Location
import model.Motion
import model.PathAlgorithm
import model.Point
import model.Position
import model.Ray
import model.TiltAngle
import model.sealedClass.Movements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import repository.LidarDataRepository
import repository.LocationRepository
import repository.PathRepository
import repository.PlannedPathRepository
import useCase.GetUiRaysUseCase
import useCase.MoveToGoalUseCase
import useCase.MoveUseCase
import useCase.ScanUseCase
import useCase.SetupLidarConfigurationUseCase
import kotlin.math.atan2
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** The commands of the view model, in virtual time. */
internal class SimulatorViewModelTest {
    private val scheduler = TestCoroutineScheduler()
    private val viewModel = viewModel()

    private fun viewModel(overrides: Module.() -> Unit = {}) = koinApplication {
        modules(
            dataModule(),
            domainModule(),
            presenterModule(),
            module {
                single<TimeSource> { scheduler.timeSource }
                single<CoroutineDispatcher> { StandardTestDispatcher(scheduler) }
                overrides()
            },
        )
    }.koin.get<SimulatorViewModel>()

    private val defaultView = LidarConfiguration(16, 48.0, 45.0)

    /** Lets the commands run and checks what the window shows then. A held key keeps driving all the time. */
    private fun awaitState(
        of: SimulatorViewModel = viewModel,
        condition: (SimulatorState) -> Boolean,
    ): SimulatorState {
        scheduler.advanceTimeBy(100.milliseconds)
        scheduler.runCurrent()
        return of.state.value.also { assertTrue("$it", condition(it)) }
    }

    private fun withAutopilot(autopilot: suspend () -> Unit) = viewModel {
        single<MoveToGoalUseCase> {
            object : MoveToGoalUseCase {
                override suspend fun execute() = autopilot()
            }
        }
    }

    @Test
    fun `GIVEN a new view model THEN the default configuration is applied and the walls are seen`() {
        val state = awaitState { it.view != null && it.detections.isNotEmpty() }

        assertEquals(defaultView, state.view)
        assertEquals(16, state.worldRays.size)
        assertEquals(17, state.sensorRays.size)
        assertEquals(viewModel.locations.first().start, state.position)
        assertEquals(viewModel.locations.first().walls, state.location?.walls)
    }

    @Test
    fun `GIVEN changed lidar parameters THEN they are applied`() {
        awaitState { it.view != null }

        viewModel.changeLidar { LidarSettings(sectors = 8, fov = 48, visible = 40, measured = 50) }

        val state = awaitState { it.view?.sectors == 8 && it.worldRays.size == 8 }
        assertEquals(LidarConfiguration(8, 48.0, 40.0), state.view)
        // The borders of 8 sectors
        assertEquals(9, state.sensorRays.size)
    }

    @Test
    fun `GIVEN changes faster than the lidar THEN only the last one is applied`() {
        val applied = mutableListOf<LidarConfiguration>()
        val viewModel = viewModel {
            single<SetupLidarConfigurationUseCase> {
                object : SetupLidarConfigurationUseCase {
                    override suspend fun execute(configuration: LidarConfiguration) {
                        applied += configuration
                        delay(10.milliseconds)
                    }
                }
            }
        }
        scheduler.runCurrent()

        // While the first one is still being applied
        (1..150).forEach { range -> viewModel.changeLidar { it.copy(measured = range) } }
        awaitState(viewModel) { viewModel.lidar.value.measured == 150 }
        assertEquals(listOf(50.0, 150.0), applied.map { it.maxRange })

        // Only the picture depends on the visible range
        viewModel.changeLidar { it.copy(visible = 10) }
        awaitState(viewModel) { true }
        assertEquals(2, applied.size)
    }

    @Test
    fun `GIVEN a change that the lidar fails on THEN a message is shown and the next one works`() {
        val applied = mutableListOf<Int>()
        val viewModel = viewModel {
            single<SetupLidarConfigurationUseCase> {
                object : SetupLidarConfigurationUseCase {
                    override suspend fun execute(configuration: LidarConfiguration) {
                        if (configuration.sectors == 8) error("broken")
                        applied += configuration.sectors
                    }
                }
            }
        }
        awaitState(viewModel) { true }

        viewModel.changeLidar { it.copy(sectors = 8) }
        awaitState(viewModel) { viewModel.message.value?.text == "Unexpected error: broken" }
        viewModel.changeLidar { it.copy(sectors = 9) }
        awaitState(viewModel) { true }

        assertEquals(listOf(16, 9), applied)
    }

    @Test
    fun `GIVEN the lidar changes during a drive THEN every picture belongs to one configuration`() {
        val viewModel = viewModel {
            single<SetupLidarConfigurationUseCase> {
                object : SetupLidarConfigurationUseCase {
                    // Slow, so the settings change and the robot scans by itself in the meantime
                    override suspend fun execute(configuration: LidarConfiguration) {
                        delay(5.milliseconds)
                        get<LidarDataRepository>().setConfiguration(configuration)
                        delay(5.milliseconds)
                        get<ScanUseCase>().execute()
                    }
                }
            }
        }
        val pictures = mutableListOf<SimulatorState>()
        val collecting = CoroutineScope(StandardTestDispatcher(scheduler))
            .launch { viewModel.state.collect(pictures::add) }
        awaitState(viewModel) { it.view != null }
        viewModel.press(Movements.MoveForward)

        for (step in 0 until 40) {
            viewModel.changeLidar { it.copy(sectors = 1 + step % 32, fov = 16 + step, visible = 5 + step) }
            scheduler.advanceTimeBy(7.milliseconds)
            scheduler.runCurrent()
        }
        collecting.cancel()

        assertTrue(pictures.map { it.position }.distinct().size > 5)
        assertTrue(pictures.map { it.view }.distinct().size > 20)
        pictures.mapNotNull { state -> state.view?.let { state to it } }.forEach { (state, view) ->
            assertEquals(view.sectors, state.worldRays.size)
            assertEquals(2 * view.sectors, state.seenArea.size)
            assertEquals(view.sectors + 1, state.sensorRays.size)
            // The first and the last measuring ray are half a sector away from the edges
            val rays = state.worldRays.map { ray -> atan2(ray.end.y - ray.start.y, ray.end.x - ray.start.x) }
            val between = Math.toDegrees(rays.max() - rays.min())
            assertEquals(view.horizontalFov - view.sectorAngle, between, 1e-6)
        }
    }

    @Test
    fun `GIVEN the autopilot fails unexpectedly THEN it stops and a message is shown`() {
        val failure = CompletableDeferred<Unit>()
        val viewModel = withAutopilot {
            failure.await()
            throw CurrentPositionNotDefinedException()
        }
        viewModel.toggleMoveToGoal()
        awaitState(viewModel) { it.movement == Movement.MOVING }

        failure.complete(Unit)

        awaitState(viewModel) {
            it.movement == Movement.STOPPED &&
                viewModel.message.value?.text == "Unexpected error: CurrentPositionNotDefinedException"
        }
    }

    @Test
    fun `GIVEN a failing command THEN a message is shown and the next ones work`() {
        val viewModel = viewModel {
            single<MoveUseCase> {
                object : MoveUseCase {
                    override suspend fun execute(motion: Motion, elapsed: Duration) = error("broken")
                }
            }
        }

        viewModel.press(Movements.MoveForward)
        awaitState(viewModel) { viewModel.message.value?.text == "Unexpected error: broken" }
        viewModel.setGoal("1", "2")

        awaitState(viewModel) { it.goal == Point(1, 2) }
    }

    @Test
    fun `GIVEN the state cannot be calculated THEN a message tells that the picture is frozen`() {
        var isBroken = false
        val viewModel = viewModel {
            single<GetUiRaysUseCase> {
                object : GetUiRaysUseCase {
                    override fun execute(configuration: LidarConfiguration) =
                        if (isBroken) error("broken") else emptyList<Ray>()
                }
            }
        }
        awaitState(viewModel) { it.view == defaultView }
        isBroken = true

        viewModel.changeLidar { it.copy(sectors = 8) }

        awaitState(viewModel) {
            viewModel.message.value?.text == "The picture is frozen, restart the app: broken" && it.view == defaultView
        }
    }

    @Test
    fun `GIVEN the autopilot is cancelled by itself THEN it stops without a message`() {
        val viewModel = withAutopilot { throw CancellationException() }

        viewModel.toggleMoveToGoal()
        viewModel.setGoal("1", "2")

        val state = awaitState(viewModel) { it.goal != null && it.movement == Movement.STOPPED }
        assertNull(viewModel.message.value)
    }

    @Test
    fun `GIVEN a drive THEN the explored cells are collected only while somebody follows them`() {
        viewModel.setGoal("0", "15")
        viewModel.toggleMoveToGoal()
        awaitState { it.plannedPath.isNotEmpty() }
        assertTrue(viewModel.exploredCells.value == null)

        val follower = CoroutineScope(StandardTestDispatcher(scheduler))
        follower.launch { viewModel.exploredCells.collect {} }
        awaitState { viewModel.exploredCells.value.orEmpty().contains(Point(0, 15)) }

        viewModel.toggleMoveToGoal()
        awaitState { viewModel.exploredCells.value == null }
        viewModel.toggleMoveToGoal()
        awaitState { !viewModel.exploredCells.value.isNullOrEmpty() }
        follower.cancel()
        awaitState { viewModel.exploredCells.value == null }
    }

    @Test
    fun `GIVEN the settings of the map THEN the state has them`() {
        awaitState { it.isPlannedPathVisible && !it.areExploredCellsVisible && it.algorithm == PathAlgorithm.A_STAR }

        viewModel.showPlannedPath(false)
        viewModel.showExploredCells(true)

        awaitState { !it.isPlannedPathVisible && it.areExploredCellsVisible }
    }

    @Test
    fun `GIVEN an algorithm that is not implemented THEN it cannot be selected`() {
        val viewModel = viewModel { single<PathRepository> { OnlyAStar(get()) } }
        assertEquals(setOf(PathAlgorithm.A_STAR), viewModel.algorithms)
        viewModel.setGoal("0", "15")

        viewModel.selectAlgorithm(PathAlgorithm.D_STAR_LITE)
        viewModel.toggleMoveToGoal()

        awaitState(viewModel) { it.algorithm == PathAlgorithm.A_STAR && it.plannedPath.isNotEmpty() }
        assertNull(viewModel.message.value)
        viewModel.toggleMoveToGoal()
    }

    @Test
    fun `GIVEN a drive WHEN another algorithm is selected THEN it goes on, and the choice stays after it`() {
        assertEquals(PathAlgorithm.entries.toSet(), viewModel.algorithms)
        viewModel.setGoal("0", "15")
        viewModel.toggleMoveToGoal()
        val before = awaitState(viewModel) { it.plannedPath.isNotEmpty() }.position!!.currentCoordinates

        viewModel.selectAlgorithm(PathAlgorithm.D_STAR_LITE)

        val isSelected = { state: SimulatorState -> state.algorithm == PathAlgorithm.D_STAR_LITE }
        awaitState(viewModel) {
            isSelected(it) &&
                it.movement == Movement.MOVING &&
                it.plannedPath.isNotEmpty() &&
                it.position!!.currentCoordinates.getDistance(before) > 0.1
        }
        viewModel.setGoal("0", "10")
        awaitState(viewModel) { isSelected(it) && it.movement == Movement.MOVING }
        viewModel.toggleMoveToGoal()
        awaitState(viewModel) { isSelected(it) && it.movement == Movement.STOPPED }
        viewModel.setLocation(viewModel.locations.last())
        awaitState(viewModel) { isSelected(it) && it.location == viewModel.locations.last() }
    }

    @Test
    fun `GIVEN a stopped autopilot ends late THEN the new one is still moving`() {
        val lastStep = CompletableDeferred<Unit>()
        var runs = 0
        val viewModel = withAutopilot {
            val first = runs++ == 0
            try {
                awaitCancellation()
            } finally {
                if (first) withContext(NonCancellable) { lastStep.await() }
            }
        }
        viewModel.toggleMoveToGoal()
        awaitState(viewModel) { it.movement == Movement.MOVING }
        viewModel.toggleMoveToGoal()
        awaitState(viewModel) { it.movement == Movement.STOPPED }
        viewModel.toggleMoveToGoal()
        awaitState(viewModel) { it.movement == Movement.MOVING }

        lastStep.complete(Unit)
        // Runs after the old job has ended, the commands are executed in order.
        viewModel.setGoal("1", "2")

        assertEquals(Movement.MOVING, awaitState(viewModel) { it.goal != null }.movement)
        viewModel.toggleMoveToGoal()
    }

    @Test
    fun `GIVEN no path to the goal THEN a message is shown and the button offers to start again`() {
        val viewModel = withAutopilot { throw PathNotExistException() }

        viewModel.toggleMoveToGoal()

        val state = awaitState(viewModel) {
            viewModel.message.value?.text == "No path to this goal" && it.movement == Movement.STOPPED
        }
        assertEquals("Go to goal", state.movement.buttonText)
        assertEquals(listOf("Go to goal", "Stop"), Movement.entries.map { it.buttonText })
    }

    @Test
    fun `GIVEN any known failure of the autopilot THEN its message is shown`() {
        val messages = mapOf(
            GoalPointNotDefinedException() to "Goal point not defined",
            GoalTooFarException() to "Goal is too far",
            RobotStuckException() to "Robot is stuck on the way to the goal",
        )
        messages.forEach { (failure, text) ->
            val viewModel = withAutopilot { throw failure }

            viewModel.toggleMoveToGoal()

            awaitState(viewModel) { viewModel.message.value?.text == text && it.movement == Movement.STOPPED }
        }
    }

    @Test
    fun `GIVEN walls within the range THEN the measuring rays end at them`() {
        // The first location is a closed room, so every ray hits a wall.
        val state = awaitState { it.worldRays.isNotEmpty() }

        state.worldRays.forEach { ray ->
            assertTrue("$ray", ray.end.x in -10.01..10.01 && ray.end.y in -10.01..20.01)
            assertTrue("$ray", ray.start.getDistance(ray.end) < 25)
        }
    }

    @Test
    fun `GIVEN a ray that reaches no wall THEN it has its full length`() {
        viewModel.changeLidar { it.copy(sectors = 1, measured = 5) }

        val ray = awaitState { it.worldRays.size == 1 }.worldRays.single()

        assertEquals(5.0, ray.start.getDistance(ray.end), 1e-9)
    }

    @Test
    fun `GIVEN a switched location THEN the robot starts where it says and only its walls are shown`() {
        val room = viewModel.locations.first()
        val other = room.copy(
            name = "other",
            walls = listOf(Line(Point(90, 120), Point(110, 120))),
            start = Position(Point(100, 100), TiltAngle.ofDegrees(0.0)),
        )
        viewModel.setGoal("0", "5")
        viewModel.press(Movements.MoveForward)
        awaitState { it.goal != null && it.trajectory.isNotEmpty() }

        viewModel.setLocation(other)

        val state = awaitState { state ->
            state.position == other.start &&
                state.goal == null &&
                state.trajectory.isEmpty() &&
                state.location?.walls == other.walls &&
                state.worldRays.all { it.start == other.start.currentCoordinates }
        }
        assertEquals(16, state.detections.size)
        state.worldRays.forEach { assertEquals(120.0, it.end.y, 1e-9) }
    }

    @Test
    fun `GIVEN a large location THEN the map gets all of it, also what is far from the robot`() {
        assertEquals(viewModel.locations.first(), awaitState { it.position != null }.location)
        val large = viewModel.locations[3]

        viewModel.setLocation(large)

        awaitState { it.location == large }
    }

    @Test
    fun `GIVEN own locations THEN the first one is selected with its start position`() {
        val start = Position(Point(3, 4), TiltAngle.ofDegrees(90.0))
        val location = Location("own", listOf(Line(Point(-20, -20), Point(-20, 20))), start)
        val viewModel = viewModel {
            single<LocationRepository> {
                object : LocationRepository {
                    override fun getLocations() = listOf(location)
                }
            }
        }

        assertEquals(listOf(location), viewModel.locations)
        awaitState(viewModel) { it.position == start && it.location?.walls == location.walls }
    }

    @Test
    fun `GIVEN a goal that is not a whole number THEN a message is shown and the goal is kept`() {
        viewModel.setGoal("1", "2")

        viewModel.setGoal("1.5", "2")
        awaitState { viewModel.message.value?.text == "Enter whole numbers for X and Y" && it.goal == Point(1, 2) }
        viewModel.setGoal("3", "")

        awaitState { viewModel.message.value?.id == 2L && it.goal == Point(1, 2) }
    }

    @Test
    fun `GIVEN the trajectory is switched THEN it is hidden and shown again`() {
        assertTrue(awaitState { it.position != null }.isTrajectoryVisible)

        viewModel.showTrajectory(false)
        awaitState { !it.isTrajectoryVisible }
        viewModel.showTrajectory(true)

        awaitState { it.isTrajectoryVisible }
    }

    @Test
    fun `GIVEN the autopilot drives THEN its path is shown even without the trajectory until it stops`() {
        val goal = Point(0, 15)
        viewModel.setGoal("0", "15")
        viewModel.showTrajectory(false)
        awaitState { it.goal == goal && it.plannedPath.isEmpty() }

        val stops = listOf(
            { viewModel.toggleMoveToGoal() },
            { viewModel.press(Movements.MoveBackward) },
            { viewModel.setLocation(viewModel.locations.first()) },
        )
        stops.forEach { stop ->
            viewModel.toggleMoveToGoal()
            awaitState { it.plannedPath == listOf(goal) && !it.isTrajectoryVisible }

            stop()

            awaitState { it.plannedPath.isEmpty() && it.movement == Movement.STOPPED }
            viewModel.releaseAll()
        }

        viewModel.setGoal("0", "15")
        viewModel.toggleMoveToGoal()
        awaitState { it.plannedPath == listOf(goal) }
        scheduler.advanceUntilIdle()
        awaitState { it.plannedPath.isEmpty() && it.position?.currentCoordinates == goal }
    }

    @Test
    fun `GIVEN a stopped autopilot ends late THEN its path is hidden at once`() {
        val search = CompletableDeferred<Unit>()
        val viewModel = viewModel {
            single<MoveToGoalUseCase> {
                object : MoveToGoalUseCase {
                    override suspend fun execute() {
                        get<PlannedPathRepository>().setPath(listOf(Point(1, 2)))
                        withContext(NonCancellable) { search.await() }
                    }
                }
            }
        }
        viewModel.toggleMoveToGoal()
        awaitState(viewModel) { it.plannedPath == listOf(Point(1, 2)) }

        viewModel.toggleMoveToGoal()

        awaitState(viewModel) { it.plannedPath.isEmpty() }
        search.complete(Unit)
    }

    @Test
    fun `GIVEN a wall on one side THEN the sensor view shows it on the same side`() {
        for (x in listOf(-10, 10)) {
            val wall = Line(Point(x, 5), Point(x, 30))
            val location = viewModel.locations.first().copy(walls = listOf(wall))

            viewModel.setLocation(location)

            val detections = awaitState { it.location == location && it.detections.isNotEmpty() }.detections
            assertTrue("$detections", detections.all { it.startPoint.x * x > 0 && it.endPoint.x * x > 0 })
        }
    }
}
