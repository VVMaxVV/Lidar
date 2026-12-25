package viewModel

import exception.GoalPointNotDefinedException
import exception.PathNotExistException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
import useCase.GetCurrentPositionUseCase
import useCase.GetGoalPointUseCase
import useCase.GetLocationsUseCase
import useCase.GetObstaclesAroundUseCase
import useCase.GetScanResultUseCase
import useCase.GetTrajectoryUseCase
import useCase.GetUiRaysUseCase
import useCase.MoveToGoalUseCase
import useCase.MoveUseCase
import useCase.SetCurrentPositionUseCase
import useCase.SetGoalPointUseCase
import useCase.SetSampleLocationUseCase
import useCase.SetupLidarConfigurationUseCase
import util.consts.DefaultValues

private const val MINI_MAP_RANGE = 50.0

/** Part of the state that only the UI owns. */
private data class UiSettings(
    val view: LidarConfiguration? = null,
    val isTrajectoryVisible: Boolean = true,
    val movement: Movement = Movement.STOPPED,
    val message: Message? = null,
    /** Grows with every location switch, so that walls are read again even at the same position. */
    val location: Int = 0,
)

/** A view together with the displayed rays built for it. */
private data class Sensor(val view: LidarConfiguration?, val rays: List<Ray>)

private data class Scan(val sensor: Sensor, val worldRays: List<Ray>, val detections: List<Line>)

/** A position together with the walls around it. */
private data class Surroundings(val location: Int, val position: Position?, val walls: List<Line>)

@OptIn(ExperimentalCoroutinesApi::class)
internal class SimulatorViewModel(
    private val setCurrentPositionUseCase: SetCurrentPositionUseCase,
    private val setGoalPointUseCase: SetGoalPointUseCase,
    private val setSampleLocationUseCase: SetSampleLocationUseCase,
    private val setupLidarConfigurationUseCase: SetupLidarConfigurationUseCase,
    private val moveUseCase: MoveUseCase,
    private val moveToGoalUseCase: MoveToGoalUseCase,
    private val clearTrajectoryUseCase: ClearTrajectoryUseCase,
    private val getUiRaysUseCase: GetUiRaysUseCase,
    private val getObstaclesAroundUseCase: GetObstaclesAroundUseCase,
    private val distanceToCollisionMapper: DistanceToCollisionMapper,
    getCurrentPositionUseCase: GetCurrentPositionUseCase,
    getLocationsUseCase: GetLocationsUseCase,
    getGoalPointUseCase: GetGoalPointUseCase,
    getTrajectoryUseCase: GetTrajectoryUseCase,
    getScanResultUseCase: GetScanResultUseCase,
) {
    private val settings = MutableStateFlow(UiSettings())

    /** Shows what no command expected. Cancellation does not come here. */
    private val errorHandler = CoroutineExceptionHandler { _, error ->
        error.printStackTrace()
        showMessage("Unexpected error: ${error.message ?: error.javaClass.simpleName}")
    }

    // All commands run one at a time, so the repositories are never changed from two threads.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1) + errorHandler)
    private var moveToGoalJob: Job? = null

    /** The locations that can be selected, the first one is selected at start. */
    val locations: List<Location> = getLocationsUseCase.execute()

    // Each derived value is recalculated only when its own inputs change. Values that are drawn
    // together travel together, so the state never mixes new settings with old rays or walls.
    private val surroundings = combine(
        settings.map { it.location }.distinctUntilChanged(),
        getCurrentPositionUseCase.execute(),
    ) { location, position -> location to position }
        .runningFold(null as Surroundings?) { previous, (location, position) ->
            val moved = previous == null ||
                previous.location != location ||
                previous.position?.currentCoordinates != position?.currentCoordinates
            val walls = if (moved) getObstaclesAroundUseCase.execute(MINI_MAP_RANGE) else previous!!.walls
            Surroundings(location, position, walls)
        }
        .filterNotNull()

    private val sensor = settings
        .map { it.view }
        .distinctUntilChanged()
        .map { view -> Sensor(view, view?.let(getUiRaysUseCase::execute).orEmpty()) }

    private val scan = combine(getScanResultUseCase.execute(), sensor) { result, sensor ->
        val detections = sensor.view?.let { distanceToCollisionMapper.toLinesOnView(result.distances, it) }.orEmpty()
        Scan(sensor, result.rays, detections)
    }

    val state: StateFlow<SimulatorState> = combine(
        settings,
        surroundings,
        getGoalPointUseCase.execute(),
        getTrajectoryUseCase.execute(),
        scan,
    ) { ui, surroundings, goal, trajectory, scan ->
        SimulatorState(
            position = surroundings.position,
            goal = goal,
            trajectory = trajectory,
            walls = surroundings.walls,
            worldRays = scan.worldRays,
            sensorRays = scan.sensor.rays,
            detections = scan.detections,
            view = scan.sensor.view,
            isTrajectoryVisible = ui.isTrajectoryVisible,
            movement = ui.movement,
            message = ui.message,
        )
    }.stateIn(scope, SharingStarted.Eagerly, SimulatorState())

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

    fun move(movement: Movements) {
        scope.launch {
            moveUseCase.execute(movement)
        }
    }

    fun setLocation(location: Location) {
        scope.launch {
            stopMoving()
            setSampleLocationUseCase.execute(location)
            settings.update { it.copy(location = it.location + 1) }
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
            if (moveToGoalJob?.isActive == true) {
                stopMoving()
                return@launch
            }
            startMoving()
        }
    }

    private fun startMoving() {
        settings.update { it.copy(movement = Movement.MOVING) }
        val job = scope.launch {
            try {
                moveToGoalUseCase.execute()
                showMessage("Destination reached")
            } catch (e: PathNotExistException) {
                settings.update { it.copy(movement = Movement.NOT_POSSIBLE) }
                showMessage("Path to goal not exist")
            } catch (e: GoalPointNotDefinedException) {
                showMessage("Goal point not defined")
            }
        }
        moveToGoalJob = job
        // However the job ends, unless a newer one has taken its place.
        job.invokeOnCompletion {
            if (moveToGoalJob === job) {
                settings.update {
                    if (it.movement == Movement.MOVING) it.copy(movement = Movement.STOPPED) else it
                }
            }
        }
    }

    fun toggleTrajectory() = settings.update { it.copy(isTrajectoryVisible = !it.isTrajectoryVisible) }

    fun clearTrajectory() {
        scope.launch { clearTrajectoryUseCase.execute() }
    }

    private fun stopMoving() {
        moveToGoalJob?.cancel()
        settings.update { it.copy(movement = Movement.STOPPED) }
    }

    private fun showMessage(text: String) {
        settings.update { it.copy(message = Message((it.message?.id ?: 0) + 1, text)) }
    }
}
