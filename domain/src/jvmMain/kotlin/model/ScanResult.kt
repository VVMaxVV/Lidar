package model

import model.sealedClass.DistanceToCollision

/** One ray of the lidar. [hit] is the nearest wall point on it, or null if the ray reaches no wall. */
data class Measurement(val ray: Ray, val hit: Point?, val distance: DistanceToCollision)

/**
 * @param measurements one entry per sector, misses too: the index of an entry is the number of its sector
 * @param position where the robot was, or null if nothing has been scanned yet
 * @param configuration what the lidar measured with, it may have been changed since then
 */
data class ScanResult(
    val measurements: List<Measurement> = emptyList(),
    val position: Position? = null,
    val configuration: LidarConfiguration? = null,
) {
    val rays get() = measurements.map { it.ray }
    val distances get() = measurements.map { it.distance }

    /** Only the rays that reach a wall have a hit. */
    val hits get() = measurements.mapNotNull { it.hit }
}
