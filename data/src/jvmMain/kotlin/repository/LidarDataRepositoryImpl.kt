package repository
import repository.PathRepository

import androidx.compose.ui.geometry.Offset
import factory.RaysFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mapper.OffsetMapper
import mapper.PointMapper
import model.AABBBox
import model.Line
import model.Point
import model.Position
import model.Ray
import model.RayTracingConfiguration
import model.sealedClass.DistanceToCollision
import util.compareTo
import util.div
import util.getPointIntersectionOfLines
import util.minus

internal class LidarDataRepositoryImpl(
    private val obstacleRepository: ObstaclesRepository,
    private val raysFactory: RaysFactory,
    private val pointMapper: PointMapper,
    private val offsetMapper: OffsetMapper,
    private val pathRepository: PathRepository
) : LidarDataRepository, CurrentPositionRepository {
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
            val aabbBox: AABBBox?
            raysFactory.get(
                RayTracingConfiguration(3, configuration.horizontalFov, configuration.maxLength),
                position
            ).also { rayList ->
                aabbBox =
                    pointMapper.getAABBBox(
                        mutableSetOf(offsetMapper.toPoint(rayList[0].start)).also { pointSet ->
                            rayList.forEach {
                                pointSet.add(offsetMapper.toPoint(it.end))
                            }
                        }.toList()
                    )
            }
            aabbBox?.let { box ->
                val obstacleList = obstacleRepository.getLinesWithinPoints(box.firstPoint, box.secondPoint)
                // numbersOfRay counts the sector borders; one ray is measured through each sector centre.
                val sectors = configuration.numbersOfRay - 1
                raysFactory.get(
                    RayTracingConfiguration(
                        sectors,
                        configuration.horizontalFov - configuration.horizontalFov / sectors,
                        configuration.maxLength
                    ),
                    position
                ).also { rayListFlow.value = it }.forEach { ray ->
                    val point = getNearestInterceptionPoint(getDistanceToAllIntersectionForRay(ray, obstacleList))
                    point?.let(interceptions::add)
                    // One entry per ray, misses too: the index of an entry is the number of its sector.
                    distanceToIntersection.add(
                        point?.let { toNearestObstacle(position.currentCoordinates.getDistance(it)) }
                            ?: DistanceToCollision.OutOfBound
                    )
                }
            }
        }
        listPointInterception = interceptions
        pathRepository.addObstacle(interceptions)
        distanceToCollisionFlow.value = distanceToIntersection
    }

    private fun getDistanceToAllIntersectionForRay(ray: Ray, obstaclesList: List<Line>): List<Point?> {
        val allIntersectionDistanceForRay = mutableListOf<Point?>()
        obstaclesList.forEach { line ->
            getPointIntersectionOfLines(
                ray,
                Ray(
                    Offset(line.startPoint.x.toFloat(), line.startPoint.y.toFloat()),
                    Offset(
                        line.endPoint.x.toFloat(),
                        line.endPoint.y.toFloat()
                    )
                )
            ).also {
                allIntersectionDistanceForRay.add(it)
            }
        }
        return allIntersectionDistanceForRay
    }

    private fun getNearestInterceptionPoint(
        allPointsIntersection: List<Point?>
    ): Point? {
        position.value?.let { position ->
            if (allPointsIntersection.filterNotNull().isNotEmpty()) {
                return allPointsIntersection.filterNotNull().minBy { position.currentCoordinates.getDistance(it) }
            }
        }
        return null
    }

    private fun toNearestObstacle(
        length: Number
    ): DistanceToCollision {
        rayTracingConfiguration?.let {
            if (it.maxLength > length) return DistanceToCollision.WithinMeasurement(length)
        }
        return DistanceToCollision.OutOfBound
    }
}
