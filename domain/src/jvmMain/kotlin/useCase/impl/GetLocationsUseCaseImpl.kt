package useCase.impl

import model.Location
import repository.LocationRepository
import useCase.GetLocationsUseCase

internal class GetLocationsUseCaseImpl(private val locationRepository: LocationRepository) : GetLocationsUseCase {
    override fun execute(): List<Location> = locationRepository.getLocations()
}
