package useCase.impl

import model.Motion
import service.SimulationLoop
import useCase.DriveUseCase
import useCase.MoveUseCase

internal class DriveUseCaseImpl(private val loop: SimulationLoop, private val moveUseCase: MoveUseCase) :
    DriveUseCase {
    override suspend fun execute(motion: () -> Motion?) = loop.run { elapsed ->
        motion()?.let { moveUseCase.execute(it, elapsed) } != null
    }
}
