package useCase.impl

import exception.CurrentPositionNotDefinedException
import model.Motion
import model.MoveResult
import model.Point
import model.Position
import repository.CurrentPositionRepository
import repository.LidarDataRepository
import repository.PathRepository
import repository.TrajectoryRepository
import service.CollisionDetector
import useCase.MoveUseCase
import useCase.ScanUseCase
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.DurationUnit

/** The lidar scans again after this distance or turn in degrees. */
private const val SCAN_DISTANCE = 0.5
private const val SCAN_ANGLE = 5.0

/** Distance between two points of the trajectory. */
private const val TRAJECTORY_SPACING = 0.5

internal class MoveUseCaseImpl(
    private val currentPositionRepository: CurrentPositionRepository,
    private val lidarDataRepository: LidarDataRepository,
    private val pathRepository: PathRepository,
    private val trajectoryRepository: TrajectoryRepository,
    private val collisionDetector: CollisionDetector,
    private val scanUseCase: ScanUseCase,
) : MoveUseCase {
    override suspend fun execute(motion: Motion, elapsed: Duration): MoveResult {
        val from = currentPositionRepository.getCurrentPosition().value ?: throw CurrentPositionNotDefinedException()
        val wanted = motion.moveFreely(from, elapsed.toDouble(DurationUnit.SECONDS))
        val stop = collisionDetector.follow(from.currentCoordinates, wanted.currentCoordinates)
        val position = wanted.movedTo(stop.point)

        currentPositionRepository.setCurrentPosition(position)
        if (stop.point != from.currentCoordinates) addToTrajectory(from.currentCoordinates, stop.point)
        stop.contact?.let { pathRepository.addObstacle(listOf(it)) }
        if (isScanOutdated(position)) scanUseCase.execute()
        return MoveResult(from.currentCoordinates.getDistance(stop.point), stop.contact)
    }

    private fun addToTrajectory(from: Point, to: Point) {
        val last = trajectoryRepository.getTrajectory().value.lastOrNull() ?: from.also(trajectoryRepository::addPoint)
        if (last.getDistance(to) >= TRAJECTORY_SPACING) trajectoryRepository.addPoint(to)
    }

    private fun isScanOutdated(position: Position): Boolean {
        val scanned = lidarDataRepository.getScanResult().value.position ?: return true
        return scanned.currentCoordinates.getDistance(position.currentCoordinates) >= SCAN_DISTANCE ||
            abs(scanned.currentTiltAngle.turnTo(position.currentTiltAngle)) >= SCAN_ANGLE
    }
}
