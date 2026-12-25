package viewModel

import exception.GoalPointNotDefinedException
import exception.PathNotExistException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import model.Ray
import mapper.DistanceToCollisionMapper
import model.Point
import model.Position
import model.RayTracingConfiguration
import model.TiltAngle
import model.sealedClass.LocationSample
import model.sealedClass.Movements
import useCase.ClearTrajectoryUseCase
import useCase.GetCurrentPositionUseCase
import useCase.GetDistanceToCollisionUseCase
import useCase.GetGoalPointUseCase
import useCase.GetObstaclesAroundUseCase
import useCase.GetRaysOnPlaneUseCase
import useCase.GetTrajectoryUseCase
import useCase.GetUiRaysUseCase
import useCase.MoveToGoalUseCase
import useCase.MoveUseCase
import useCase.SetCurrentPositionUseCase
import useCase.SetGoalPointUseCase
import useCase.SetSampleLocationUseCase
import useCase.SetupRayTracingConfigurationUseCase

private const val MINI_MAP_RANGE = 50

/** Part of the state that only the UI owns. */
private data class UiSettings(
    val config: RayTracingConfiguration? = null,
    val visibleRange: Float? = null,
    val isTrajectoryVisible: Boolean = true,
    val movement: Movement = Movement.STOPPED,
    val message: Message? = null,
    /** Grows with every location switch, so that walls are read again even at the same position. */
    val location: Int = 0
)

private data class View(val config: RayTracingConfiguration?, val visibleRange: Float?)

private data class Scan(val worldRays: List<Ray>, val detections: List<Pair<Offset, Offset>>)

@OptIn(ExperimentalCoroutinesApi::class)
internal class SimulatorViewModel(
    private val setCurrentPositionUseCase: SetCurrentPositionUseCase,
    private val setGoalPointUseCase: SetGoalPointUseCase,
    private val setSampleLocationUseCase: SetSampleLocationUseCase,
    private val setupRayTracingConfigurationUseCase: SetupRayTracingConfigurationUseCase,
    private val moveUseCase: MoveUseCase,
    private val moveToGoalUseCase: MoveToGoalUseCase,
    private val clearTrajectoryUseCase: ClearTrajectoryUseCase,
    private val getUiRaysUseCase: GetUiRaysUseCase,
    private val getObstaclesAroundUseCase: GetObstaclesAroundUseCase,
    private val distanceToCollisionMapper: DistanceToCollisionMapper,
    getCurrentPositionUseCase: GetCurrentPositionUseCase,
    getGoalPointUseCase: GetGoalPointUseCase,
    getTrajectoryUseCase: GetTrajectoryUseCase,
    getRaysOnPlaneUseCase: GetRaysOnPlaneUseCase,
    getDistanceToCollisionUseCase: GetDistanceToCollisionUseCase
) {
    // All commands run one at a time, so the repositories are never changed from two threads.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    private val settings = MutableStateFlow(UiSettings())
    private var moveToGoalJob: Job? = null
    private var messageId = 0L

    private val position = getCurrentPositionUseCase.execute()

    // Each derived value is recalculated only when its own inputs change.
    private val view = settings.map { View(it.config, it.visibleRange) }.distinctUntilChanged()

    private val walls = combine(
        settings.map { it.location }.distinctUntilChanged(),
        position.map { it?.currentCoordinates }.distinctUntilChanged()
    ) { _, _ -> getObstaclesAroundUseCase.execute(MINI_MAP_RANGE) }

    private val sensorRays = view.map { (config, range) ->
        if (config == null || range == null) {
            emptyList()
        } else {
            getUiRaysUseCase.execute(RayTracingConfiguration(config.numbersOfRay, config.horizontalFov, range))
        }
    }

    private val scan = combine(
        getRaysOnPlaneUseCase.execute(),
        getDistanceToCollisionUseCase.execute(),
        view
    ) { rays, distances, (config, range) ->
        val detections = if (config == null || range == null) {
            emptyList()
        } else {
            distanceToCollisionMapper.toOffsetsOnView(distances, range, config)
        }
        Scan(rays, detections)
    }

    private val drawing = combine(walls, sensorRays, scan) { walls, sensorRays, scan -> Triple(walls, sensorRays, scan) }

    val state: StateFlow<SimulatorState> = combine(
        settings,
        position,
        getGoalPointUseCase.execute(),
        getTrajectoryUseCase.execute(),
        drawing
    ) { ui, position, goal, trajectory, (walls, sensorRays, scan) ->
        SimulatorState(
            position = position,
            goal = goal,
            trajectory = trajectory,
            walls = walls,
            worldRays = scan.worldRays,
            sensorRays = sensorRays,
            detections = scan.detections,
            config = ui.config,
            visibleRange = ui.visibleRange,
            isTrajectoryVisible = ui.isTrajectoryVisible,
            movement = ui.movement,
            message = ui.message
        )
    }.stateIn(scope, SharingStarted.Eagerly, SimulatorState())

    init {
        scope.launch { setCurrentPositionUseCase.execute(startPosition()) }
    }

    fun setupConfiguration(numberOfSectors: Int, horizontalFov: Number, measuredRange: Number, visibleRange: Number) {
        scope.launch {
            val config = RayTracingConfiguration(numberOfSectors + 1, horizontalFov, measuredRange)
            setupRayTracingConfigurationUseCase.execute(config)
            settings.update { it.copy(config = config, visibleRange = visibleRange.toFloat()) }
        }
    }

    fun move(movement: Movements) {
        scope.launch {
            moveUseCase.execute(movement)
        }
    }

    fun setLocation(sample: LocationSample) {
        scope.launch {
            stopMoving()
            setSampleLocationUseCase.execute(sample)
            setCurrentPositionUseCase.execute(startPosition())
            settings.update { it.copy(location = it.location + 1) }
        }
    }

    fun setGoal(x: String, y: String) {
        val goalX = x.toIntOrNull()
        val goalY = y.toIntOrNull()
        if (goalX == null || goalY == null) {
            showMessage("Incorrect goal coordinate")
        } else {
            setGoalPointUseCase.execute(Point(goalX, goalY))
        }
    }

    fun toggleMoveToGoal() {
        scope.launch {
            if (moveToGoalJob?.isActive == true) {
                stopMoving()
                return@launch
            }
            settings.update { it.copy(movement = Movement.MOVING) }
            moveToGoalJob = scope.launch {
                try {
                    moveToGoalUseCase.execute()
                    settings.update { it.copy(movement = Movement.STOPPED) }
                    showMessage("Destination reached")
                } catch (e: PathNotExistException) {
                    settings.update { it.copy(movement = Movement.NOT_POSSIBLE) }
                    showMessage("Path to goal not exist")
                } catch (e: GoalPointNotDefinedException) {
                    settings.update { it.copy(movement = Movement.STOPPED) }
                    showMessage("Goal point not defined")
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
        settings.update { it.copy(message = Message(++messageId, text)) }
    }

    private fun startPosition() = Position(Point(0f, 0f), TiltAngle(0))
}
