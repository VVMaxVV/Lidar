package repository

import model.Location

interface LocationRepository {
    /** The known locations, never empty. The first one is selected at start. */
    fun getLocations(): List<Location>
}
