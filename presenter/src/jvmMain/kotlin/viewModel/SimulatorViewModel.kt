package viewModel

import exception.GoalPointNotDefinedException
import exception.GoalTooFarException
import exception.PathNotExistException
import exception.RobotStuckException
import kotlinx.coroutines.CancellationException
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
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import mapper.DistanceToCollisionMapper
import model.LidarConfiguration
import model.Line
import model.Location
import model.PathAlgorithm
import model.Point
import model.Ray
import model.sealedClass.Movements
import useCase.ClearTrajectoryUseCase
import useCase.DriveUseCase
import useCase.GetCurrentPositionUseCase
import useCase.GetExploredCellsUseCase
import useCase.GetGoalPointUseCase
import useCase.GetLocationsUseCase
import useCase.GetPathAlgorithmsUseCase
import useCase.GetPlannedPathUseCase
import useCase.GetScanResultUseCase
import useCase.GetTrajectoryUseCase
import useCase.GetUiRaysUseCase
import useCase.MoveToGoalUseCase
import useCase.SetCurrentPositionUseCase
import useCase.SetGoalPointUseCase
import useCase.SetPathAlgorithmUseCase
import useCase.SetSampleLocationUseCase
import useCase.SetupLidarConfigurationUseCase

/** Part of the state that only the UI owns. */
private data class UiSettings(
    val isTrajectoryVisible: Boolean = true,
    val isPlannedPathVisible: Boolean = true,
    val areExploredCellsVisible: Boolean = false,
    val algorithm: PathAlgorithm = PathAlgorithm.DEFAULT,
    val movement: Movement = Movement.STOPPED,
    val location: Location,
)

/** A view together with the displayed rays built for it. */
private data class Sensor(val view: LidarConfiguration? = null, val rays: List<Ray> = emptyList())

private data class Scan(
    val view: LidarConfiguration?,
    val worldRays: List<Ray>,
    val seenArea: List<Point>,
    val sensorRays: List<Ray>,
    val detections: List<Line>,
)

/** The way of the robot behind it and in front of it. */
private data class Ways(val trajectory: List<Point>, val plannedPath: List<Point>)

internal class SimulatorViewModel(
    private val setCurrentPositionUseCase: SetCurrentPositionUseCase,
    private val setGoalPointUseCase: SetGoalPointUseCase,
    private val setPathAlgorithmUseCase: SetPathAlgorithmUseCase,
    private val setSampleLocationUseCase: SetSampleLocationUseCase,
    private val setupLidarConfigurationUseCase: SetupLidarConfigurationUseCase,
    private val driveUseCase: DriveUseCase,
    private val moveToGoalUseCase: MoveToGoalUseCase,
    private val clearTrajectoryUseCase: ClearTrajectoryUseCase,
    private val getUiRaysUseCase: GetUiRaysUseCase,
    private val distanceToCollisionMapper: DistanceToCollisionMapper,
    private val controls: Controls,
    dispatcher: CoroutineDispatcher,
    getCurrentPositionUseCase: GetCurrentPositionUseCase,
    getLocationsUseCase: GetLocationsUseCase,
    getGoalPointUseCase: GetGoalPointUseCase,
    getTrajectoryUseCase: GetTrajectoryUseCase,
    getPathAlgorithmsUseCase: GetPathAlgorithmsUseCase,
    getPlannedPathUseCase: GetPlannedPathUseCase,
    getExploredCellsUseCase: GetExploredCellsUseCase,
    getScanResultUseCase: GetScanResultUseCase,
) {
    /** The locations that can be selected, the first one is selected at start. */
    val locations: List<Location> = getLocationsUseCase.execute()

    /** The algorithms that can be selected, the others are not implemented yet. */
    val algorithms: Set<PathAlgorithm> = getPathAlgorithmsUseCase.execute()

    private val settings = MutableStateFlow(UiSettings(location = locations.first()))

    private val lidarSettings = MutableStateFlow(LidarSettings())

    /** What the user has set. The lidar follows a moment later, [state] shows what it has measured with. */
    val lidar: StateFlow<LidarSettings> = lidarSettings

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
    // together travel together, so the state never mixes new settings with old rays.
    private val visibleRange = lidarSettings.map { it.visible }.distinctUntilChanged()

    /** The last one that was shown. Only [scan] uses it. */
    private var sensor = Sensor()

    // The view comes from the scan itself, because the settings may already be newer.
    private val scan = combine(getScanResultUseCase.execute(), visibleRange) { result, visibleRange ->
        val view = result.configuration?.copy(maxRange = visibleRange.toDouble())
        if (view != sensor.view) sensor = Sensor(view, view?.let(getUiRaysUseCase::execute).orEmpty())
        val seenArea = view?.let { distanceToCollisionMapper.toSeenArea(result.measurements, it) }.orEmpty()
        Scan(
            view = view,
            worldRays = result.measurements.map { it.ray.copy(end = it.hit ?: it.ray.end) },
            seenArea = seenArea,
            sensorRays = distanceToCollisionMapper.cutAtSeenArea(sensor.rays, seenArea),
            detections = view?.let { distanceToCollisionMapper.toLinesOnView(result.distances, it) }.orEmpty(),
        )
    }

    private val ways = combine(getTrajectoryUseCase.execute(), getPlannedPathUseCase.execute(), ::Ways)

    /** After an error in its calculation it never changes again, only a message tells about it. */
    val state: StateFlow<SimulatorState> = combine(
        settings,
        getCurrentPositionUseCase.execute(),
        getGoalPointUseCase.execute(),
        ways,
        scan,
    ) { ui, position, goal, ways, scan ->
        SimulatorState(
            position = position,
            goal = goal,
            trajectory = ways.trajectory,
            // A stopped autopilot can still be searching for a path, and forgets the old one only after that.
            plannedPath = if (ui.movement == Movement.MOVING) ways.plannedPath else emptyList(),
            location = ui.location,
            worldRays = scan.worldRays,
            seenArea = scan.seenArea,
            sensorRays = scan.sensorRays,
            detections = scan.detections,
            view = scan.view,
            isTrajectoryVisible = ui.isTrajectoryVisible,
            isPlannedPathVisible = ui.isPlannedPathVisible,
            areExploredCellsVisible = ui.areExploredCellsVisible,
            algorithm = ui.algorithm,
            movement = ui.movement,
        )
    }
        .catch { showError("The picture is frozen, restart the app", it) }
        .stateIn(scope, SharingStarted.Eagerly, SimulatorState())

    /**
     * The cells that the search of the present path has looked at, null while the autopilot does not drive.
     * A search that repairs the last one can look at none.
     *
     * They are not in [state], because they are collected only while somebody follows this flow.
     */
    val exploredCells: StateFlow<List<Point>?> = combine(
        getExploredCellsUseCase.execute(),
        settings.map { it.movement }.distinctUntilChanged(),
    ) { cells, movement -> cells?.takeIf { movement == Movement.MOVING }?.centres }
        .flowOn(dispatcher)
        .stateIn(scope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), null)

    init {
        // A dragged slider changes the settings faster than the lidar scans: only the last ones count then.
        scope.launch {
            lidarSettings.map { it.configuration }
                .distinctUntilChanged()
                .collect(::setupLidar)
        }
        scope.launch { setCurrentPositionUseCase.execute(locations.first().start) }
    }

    /** An error is only shown, so the next change of the settings works again. */
    private suspend fun setupLidar(configuration: LidarConfiguration) {
        try {
            setupLidarConfigurationUseCase.execute(configuration)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            showError("Unexpected error", e)
        }
    }

    /** Shown at once and applied to the lidar as soon as it is free. */
    fun changeLidar(change: (LidarSettings) -> LidarSettings) = lidarSettings.update(change)

    /** A control is pressed. It moves the robot until it is released, and takes over from the autopilot. */
    fun press(movement: Movements, source: ControlSource = ControlSource.KEYBOARD) {
        scope.launch {
            stopAutopilot()
            controls.press(movement, source)
            if (drive?.isActive != true) drive = scope.launch { driveUseCase.execute(controls::getMotion) }
        }
    }

    fun release(movement: Movements, source: ControlSource = ControlSource.KEYBOARD) {
        scope.launch { controls.release(movement, source) }
    }

    /** Stops the manual driving at once, when the keys can no longer be followed. */
    fun releaseAll() {
        scope.launch { controls.releaseAll() }
    }

    fun setLocation(location: Location) {
        scope.launch {
            stopDriving()
            setSampleLocationUseCase.execute(location)
            settings.update { it.copy(location = location) }
        }
    }

    /** Returns false if the coordinates are not whole numbers, then the goal stays as it was. */
    fun setGoal(x: String, y: String): Boolean {
        val goalX = x.toIntOrNull()
        val goalY = y.toIntOrNull()
        if (goalX == null || goalY == null) {
            showMessage("Enter whole numbers for X and Y")
            return false
        }
        scope.launch { setGoalPointUseCase.execute(Point(goalX, goalY)) }
        return true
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
                showMessage("Goal reached")
            } catch (_: PathNotExistException) {
                showMessage("No path to this goal")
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

    fun showTrajectory(isVisible: Boolean) = settings.update { it.copy(isTrajectoryVisible = isVisible) }

    fun selectAlgorithm(algorithm: PathAlgorithm) {
        if (algorithm !in algorithms) return
        scope.launch {
            setPathAlgorithmUseCase.execute(algorithm)
            settings.update { it.copy(algorithm = algorithm) }
        }
    }

    fun showPlannedPath(isVisible: Boolean) = settings.update { it.copy(isPlannedPathVisible = isVisible) }

    fun showExploredCells(isVisible: Boolean) = settings.update { it.copy(areExploredCellsVisible = isVisible) }

    fun clearTrajectory() {
        scope.launch { clearTrajectoryUseCase.execute() }
    }

    private fun showError(text: String, error: Throwable) {
        error.printStackTrace()
        showMessage("$text: ${error.message ?: error.javaClass.simpleName}")
    }

    private fun showMessage(text: String) = messages.update { Message((it?.id ?: 0) + 1, text) }
}
