package useCase

import model.Location

/**
 * Switches to another location: the goal, the trajectory, the planned path and the known obstacles are forgotten,
 * the robot is put at the start of the location and looks around.
 */
interface SetSampleLocationUseCase {
    suspend fun execute(location: Location)
}
