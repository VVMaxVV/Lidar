package useCase

import model.Location

interface GetLocationsUseCase {
    fun execute(): List<Location>
}
