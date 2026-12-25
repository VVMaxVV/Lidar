package repository

import kotlinx.coroutines.flow.StateFlow
import model.Position

interface CurrentPositionRepository {
    suspend fun setCurrentPosition(position: Position)
    fun getCurrentPosition(): StateFlow<Position?>
}
