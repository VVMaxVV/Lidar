package repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import model.Position

internal class CurrentPositionRepositoryImpl : CurrentPositionRepository {
    private val position = MutableStateFlow<Position?>(null)

    override fun setCurrentPosition(position: Position) {
        this.position.value = position
    }

    override fun getCurrentPosition(): StateFlow<Position?> = position
}
