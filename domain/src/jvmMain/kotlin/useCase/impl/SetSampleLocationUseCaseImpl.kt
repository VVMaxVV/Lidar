package useCase.impl

import model.Location
import repository.GoalPointRepository
import repository.ObstaclesRepository
import repository.PathRepository
import repository.TrajectoryRepository
import useCase.SetCurrentPositionUseCase
import useCase.SetSampleLocationUseCase

internal class SetSampleLocationUseCaseImpl(
    private val obstaclesRepository: ObstaclesRepository,
    private val pathRepository: PathRepository,
    private val goalPointRepository: GoalPointRepository,
    private val trajectoryRepository: TrajectoryRepository,
    private val setCurrentPositionUseCase: SetCurrentPositionUseCase,
) : SetSampleLocationUseCase {
    override suspend fun execute(location: Location) {
        goalPointRepository.clearGoalPoint()
        trajectoryRepository.clearTrajectory()
        pathRepository.clearMemorySpace()
        // Nothing may scan between these two lines: the new walls are only seen from the new start.
        obstaclesRepository.setLocation(location)
        setCurrentPositionUseCase.execute(location.start)
    }
}
