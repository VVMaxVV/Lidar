package repository

import factory.RaysFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mapper.PointMapper
import model.Line
import model.Point
import model.Position
import model.Ray
import model.RayTracingConfiguration
import model.sealedClass.DistanceToCollision
import repository.PathRepository
import util.getPointIntersectionOfLines

internal class LidarDataRepositoryImpl(
    private val obstacleRepository: ObstaclesRepository,
    private val raysFactory: RaysFactory,
    private val pointMapper: PointMapper,
    private val pathRepository: PathRepository,
) : LidarDataRepository,
    CurrentPositionRepository {
    private var rayTracingConfiguration: RayTracingConfiguration? = null
    private val position = MutableStateFlow<Position?>(null)

    private val distanceToCollisionFlow = MutableStateFlow<List<DistanceToCollision>>(emptyList())
    private val rayListFlow = MutableStateFlow<List<Ray>>(emptyList())

    private var listPointInterception = emptyList<Point>()

    override fun getDistanceToObstaclesCollision(): StateFlow<List<DistanceToCollision>> = distanceToCollisionFlow

    override fun getRays(): StateFlow<List<Ray>> = rayListFlow

    override suspend fun setupConfiguration(configuration: RayTracingConfiguration) {
        rayTracingConfiguration = configuration
        position.value?.let { scan(it) }
    }

    override fun getPointsInterception() = listPointInterception

    override fun getCurrentPosition(): StateFlow<Position?> = position

    override suspend fun setCurrentPosition(position: Position) {
        this.position.value = position
        scan(position)
    }

    private suspend fun scan(position: Position) {
        val interceptions = mutableListOf<Point>()
        val distanceToIntersection = mutableListOf<DistanceToCollision>()
        rayTracingConfiguration?.let { configuration ->
            // numbersOfRay counts the sector borders; one ray is measured through each sector centre.
            val sectors = configuration.numbersOfRay - 1
            val rays = raysFactory.get(
                RayTracingConfiguration(
                    sectors,
                    configuration.horizontalFov - configuration.horizontalFov / sectors,
                    configuration.maxLength,
                ),
                position,
            )
            rayListFlow.value = rays
            // The box holds every ray in full, so no wall that a ray can reach is left out.
            val box = pointMapper.getAABBBox(
                rays.map { it.end } + position.currentCoordinates,
            )
            val obstacleList = box
                ?.let { obstacleRepository.getLinesWithinPoints(it.firstPoint, it.secondPoint) }
                .orEmpty()
            rays.forEach { ray ->
                val point = getNearestInterceptionPoint(ray, obstacleList)
                point?.let(interceptions::add)
                // One entry per ray, misses too: the index of an entry is the number of its sector.
                distanceToIntersection.add(
                    point?.let { toNearestObstacle(ray.start.getDistance(it), configuration.maxLength) }
                        ?: DistanceToCollision.OutOfBound,
                )
            }
        }
        listPointInterception = interceptions
        pathRepository.addObstacle(interceptions)
        distanceToCollisionFlow.value = distanceToIntersection
    }

    private fun getNearestInterceptionPoint(ray: Ray, walls: List<Line>): Point? =
        walls.mapNotNull { getPointIntersectionOfLines(ray, it) }.minByOrNull { ray.start.getDistance(it) }

    private fun toNearestObstacle(length: Double, maxLength: Double): DistanceToCollision =
        if (maxLength > length) DistanceToCollision.WithinMeasurement(length) else DistanceToCollision.OutOfBound
}
