package repository

import kotlinx.coroutines.flow.StateFlow
import model.Point

/** What is left of the path that the autopilot drives, without the robot itself. Empty while it does not drive. */
interface PlannedPathRepository {
    fun setPath(path: List<Point>)
    fun getPath(): StateFlow<List<Point>>
    fun clearPath()
}
