package repository

import model.Line
import model.Location
import model.Point

interface ObstaclesRepository {
    fun getLinesWithinPoints(firstPoint: Point, secondPoint: Point): List<Line>
    fun setLocation(location: Location)
}
