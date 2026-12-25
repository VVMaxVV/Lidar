package factory

import model.Chunk
import model.Line
import model.Location
import model.Point
import repository.LocationRepository

/** The walls of the current location, indexed by the chunks they go through. */
internal class ObstaclesFactory(locationRepository: LocationRepository) {
    private var wallsByChunk = emptyMap<Chunk, List<Line>>()

    init {
        changeLocation(locationRepository.getLocations().first())
    }

    fun get(topLeftPoint: Point, bottomRightPoint: Point): List<Line> {
        val first = topLeftPoint.getChunk()
        val second = bottomRightPoint.getChunk()
        val lines = mutableSetOf<Line>()
        for (y in minOf(first.y, second.y)..maxOf(first.y, second.y)) {
            for (x in minOf(first.x, second.x)..maxOf(first.x, second.x)) {
                wallsByChunk[Chunk(x, y)]?.let(lines::addAll)
            }
        }
        return lines.toList()
    }

    fun changeLocation(location: Location) {
        wallsByChunk = location.walls
            .flatMap { wall -> wall.getListChunksForLine().map { chunk -> chunk to wall } }
            .groupBy({ it.first }, { it.second })
    }
}
