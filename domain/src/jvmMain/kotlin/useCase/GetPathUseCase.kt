package useCase

import model.Point
import model.Position

interface GetPathUseCase {
    suspend fun execute(start: Position, goal: Point): List<Point>
}
