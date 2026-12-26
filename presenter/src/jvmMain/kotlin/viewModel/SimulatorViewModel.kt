package viewModel

import exception.GoalPointNotDefinedException
import exception.GoalTooFarException
import exception.PathNotExistException
import exception.RobotStuckException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import mapper.DistanceToCollisionMapper
import model.LidarConfiguration
import model.Line
import model.Location
import model.Point
import model.Position
import model.Ray
import model.sealedClass.Movements
import useCase.ClearTrajectoryUseCase
import useCase.DriveUseCase
import useCase.GetCurrentPositionUseCase
import useCase.GetGoalPointUseCase
import useCase.GetLocationsUseCase
import useCase.GetObstaclesAroundUseCase
import useCase.GetPlannedPathUseCase
import useCase.GetScanResultUseCase
import useCase.GetTrajectoryUseCase
import useCase.GetUiRaysUseCase
import useCase.MoveToGoalUseCase
import useCase.SetCurrentPositionUseCase
import useCase.SetGoalPointUseCase
import useCase.SetSampleLocationUseCase
import useCase.SetupLidarConfigurationUseCase
import util.consts.DefaultValues

private const val MINI_MAP_RANGE = 50.0

/** A new one for every location switch, so that walls are read again even at the same position. */
private class Selection(val location: Location)

/** Part of the state that only the UI owns. */
private data class UiSettings(
    val view: LidarConfiguration? = null,
    val isTrajectoryVisible: Boolean = true,
    val movement: Movement = Movement.STOPPED,
    val selection: Selection,
)

/** A view together with the displayed rays built for it. */
private data class Sensor(val view: LidarConfiguration?, val rays: List<Ray>)

private data class Scan(val sensor: Sensor, val worldRays: List<Ray>, val detections: List<Line>)

/** A position together with the walls around it. */
private data class Surroundings(val selection: Selection, val position: Position?, val walls: List<Line>)

/** The way of the robot behind it and in front of it. */
private data class Ways(val trajectory: List<Point>, val plannedPath: List<Point>)

internal class SimulatorViewModel(
    private val setCurrentPositionUseCase: SetCurrentPositionUseCase,
    private val setGoalPointUseCase: SetGoalPointUseCase,
    private val setSampleLocationUseCase: SetSampleLocationUseCase,
    private val setupLidarConfigurationUseCase: SetupLidarConfigurationUseCase,
    private val driveUseCase: DriveUseCase,
    private val moveToGoalUseCase: MoveToGoalUseCase,
    private val clearTrajectoryUseCase: ClearTrajectoryUseCase,
    private val getUiRaysUseCase: GetUiRaysUseCase,
    private val getObstaclesAroundUseCase: GetObstaclesAroundUseCase,
    private val distanceToCollisionMapper: DistanceToCollisionMapper,
    private val controls: Controls,
    dispatcher: CoroutineDispatcher,
    getCurrentPositionUseCase: GetCurrentPositionUseCase,
    getLocationsUseCase: GetLocationsUseCase,
    getGoalPointUseCase: GetGoalPointUseCase,
    getTrajectoryUseCase: GetTrajectoryUseCase,
    getPlannedPathUseCase: GetPlannedPathUseCase,
    getScanResultUseCase: GetScanResultUseCase,
) {
    /** The locations that can be selected, the first one is selected at start. */
    val locations: List<Location> = getLocationsUseCase.execute()

    private val settings = MutableStateFlow(UiSettings(selection = Selection(locations.first())))

    private val messages = MutableStateFlow<Message?>(null)

    /** The last message. It does not go through [state], so it is shown even if the state fails. */
    val message: StateFlow<Message?> = messages

    /** Shows what no command expected. Cancellation does not come here. */
    private val errorHandler = CoroutineExceptionHandler { _, error -> showError("Unexpected error", error) }

    // All commands run one at a time, so the repositories are never changed from two threads.
    private val scope = CoroutineScope(SupervisorJob() + dispatcher.limitedParallelism(1) + errorHandler)

    /** The only coroutine that moves the robot: the autopilot or the manual control. Commands replace it. */
    private var drive: Job? = null

    // Each derived value is recalculated only when its own inputs change. Values that are drawn
    // together travel together, so the state never mixes new settings with old rays or walls.
    private val surroundings = combine(
        settings.map { it.selection }.distinctUntilChanged(),
        getCurrentPositionUseCase.execute(),
    ) { selection, position -> selection to position }
        .runningFold(null as Surroundings?) { previous, (selection, position) ->
            // Walls are looked up by chunks, so the same ones are found from anywhere in a chunk.
            val moved = previous == null ||
                previous.selection != selection ||
                previous.position?.currentCoordinates?.getChunk() != position?.currentCoordinates?.getChunk()
            val walls = if (moved) getObstaclesAroundUseCase.execute(MINI_MAP_RANGE) else previous!!.walls
            Surroundings(selection, position, walls)
        }
        .filterNotNull()

    private val sensor = settings
        .map { it.view }
        .distinctUntilChanged()
        .map { view -> Sensor(view, view?.let(getUiRaysUseCase::execute).orEmpty()) }

    private val scan = combine(getScanResultUseCase.execute(), sensor) { result, sensor ->
        val detections = sensor.view?.let { distanceToCollisionMapper.toLinesOnView(result.distances, it) }.orEmpty()
        val worldRays = result.measurements.map { it.ray.copy(end = it.hit ?: it.ray.end) }
        Scan(sensor, worldRays, detections)
    }

    private val ways = combine(getTrajectoryUseCase.execute(), getPlannedPathUseCase.execute(), ::Ways)

    /** After an error in its calculation it never changes again, only a message tells about it. */
    val state: StateFlow<SimulatorState> = combine(
        settings,
        surroundings,
        getGoalPointUseCase.execute(),
        ways,
        scan,
    ) { ui, surroundings, goal, ways, scan ->
        SimulatorState(
            position = surroundings.position,
            goal = goal,
            trajectory = ways.trajectory,
            // A stopped autopilot can still be searching for a path, and forgets the old one only after that.
            plannedPath = if (ui.movement == Movement.MOVING) ways.plannedPath else emptyList(),
            location = surroundings.selection.location,
            walls = surroundings.walls,
            worldRays = scan.worldRays,
            sensorRays = scan.sensor.rays,
            detections = scan.detections,
            view = scan.sensor.view,
            isTrajectoryVisible = ui.isTrajectoryVisible,
            movement = ui.movement,
        )
    }
        .catch { showError("The picture is frozen, restart the app", it) }
        .stateIn(scope, SharingStarted.Eagerly, SimulatorState())

    init {
        // The same values the parameters panel starts with.
        setupConfiguration(
            DefaultValues.DEFAULT_NUMBER_OF_SECTORS,
            DefaultValues.DEFAULT_HORIZONTAL_FOV.toDouble(),
            DefaultValues.DEFAULT_MEASURE_RAY_LENGTH.toDouble(),
            DefaultValues.DEFAULT_APPARENT_RAY_LENGTH.toDouble(),
        )
        scope.launch { setCurrentPositionUseCase.execute(locations.first().start) }
    }

    fun setupConfiguration(numberOfSectors: Int, horizontalFov: Double, measuredRange: Double, visibleRange: Double) {
        val config: LidarConfiguration
        val view: LidarConfiguration
        try {
            config = LidarConfiguration(numberOfSectors, horizontalFov, measuredRange)
            view = config.copy(maxRange = visibleRange)
        } catch (_: IllegalArgumentException) {
            showMessage("Incorrect lidar configuration")
            return
        }
        scope.launch {
            setupLidarConfigurationUseCase.execute(config)
            settings.update { it.copy(view = view) }
        }
    }

    /** A control is pressed. It moves the robot until it is released, and takes over from the autopilot. */
    fun press(movement: Movements) {
        scope.launch {
            stopAutopilot()
            controls.press(movement)
            if (drive?.isActive != true) drive = scope.launch { driveUseCase.execute(controls::getMotion) }
        }
    }

    fun release(movement: Movements) {
        scope.launch { controls.release(movement) }
    }

    /** Stops the manual driving at once, when the keys can no longer be followed. */
    fun releaseAll() {
        scope.launch { controls.releaseAll() }
    }

    fun setLocation(location: Location) {
        scope.launch {
            stopDriving()
            setSampleLocationUseCase.execute(location)
            settings.update { it.copy(selection = Selection(location)) }
        }
    }

    fun setGoal(x: String, y: String) {
        val goalX = x.toIntOrNull()
        val goalY = y.toIntOrNull()
        if (goalX == null || goalY == null) {
            showMessage("Incorrect goal coordinate")
        } else {
            scope.launch { setGoalPointUseCase.execute(Point(goalX, goalY)) }
        }
    }

    fun toggleMoveToGoal() {
        scope.launch {
            val isMoving = settings.value.movement == Movement.MOVING
            stopDriving()
            if (!isMoving) startAutopilot()
        }
    }

    private fun startAutopilot() {
        settings.update { it.copy(movement = Movement.MOVING) }
        drive = scope.launch {
            try {
                moveToGoalUseCase.execute()
                showMessage("Destination reached")
            } catch (_: PathNotExistException) {
                showMessage("Path to goal not exist")
            } catch (_: GoalPointNotDefinedException) {
                showMessage("Goal point not defined")
            } catch (_: GoalTooFarException) {
                showMessage("Goal is too far")
            } catch (_: RobotStuckException) {
                showMessage("Robot is stuck on the way to the goal")
            } finally {
                // However the drive ends, unless a command has already replaced it.
                if (drive === currentCoroutineContext().job) {
                    settings.update { it.copy(movement = Movement.STOPPED) }
                }
            }
        }
    }

    private fun stopAutopilot() {
        if (settings.value.movement == Movement.MOVING) stopDriving()
    }

    /** Nothing moves the robot after this. */
    private fun stopDriving() {
        controls.releaseAll()
        drive?.cancel()
        drive = null
        settings.update { it.copy(movement = Movement.STOPPED) }
    }

    fun toggleTrajectory() = settings.update { it.copy(isTrajectoryVisible = !it.isTrajectoryVisible) }

    fun clearTrajectory() {
        scope.launch { clearTrajectoryUseCase.execute() }
    }

    private fun showError(text: String, error: Throwable) {
        error.printStackTrace()
        showMessage("$text: ${error.message ?: error.javaClass.simpleName}")
    }

    private fun showMessage(text: String) = messages.update { Message((it?.id ?: 0) + 1, text) }
}
