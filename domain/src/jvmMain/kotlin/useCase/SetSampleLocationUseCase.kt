package useCase

import model.Location

interface SetSampleLocationUseCase {
    suspend fun execute(location: Location)
}
