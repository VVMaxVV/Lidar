package repository

import factory.ObstaclesFactory
import model.Location
import model.Point

internal class ObstaclesRepositoryImpl(private val obstaclesFactory: ObstaclesFactory) : ObstaclesRepository {
    override fun getLinesWithinPoints(firstPoint: Point, secondPoint: Point) =
        obstaclesFactory.get(firstPoint, secondPoint)

    override fun setLocation(location: Location) {
        obstaclesFactory.changeLocation(location)
    }
}
