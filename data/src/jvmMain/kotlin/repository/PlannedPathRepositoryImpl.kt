package repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import model.Point

internal class PlannedPathRepositoryImpl : PlannedPathRepository {
    private val path = MutableStateFlow<List<Point>>(emptyList())

    override fun setPath(path: List<Point>) {
        this.path.value = path
    }

    override fun getPath(): StateFlow<List<Point>> = path

    override fun clearPath() {
        path.value = emptyList()
    }
}
