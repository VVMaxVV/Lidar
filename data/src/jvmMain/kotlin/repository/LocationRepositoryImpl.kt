package repository

import factory.loadLocations
import model.Location

internal class LocationRepositoryImpl : LocationRepository {
    private val locations = loadLocations()

    override fun getLocations(): List<Location> = locations
}
