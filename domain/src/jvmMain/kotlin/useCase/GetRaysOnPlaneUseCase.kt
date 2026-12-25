package useCase

import kotlinx.coroutines.flow.StateFlow
import model.Ray

interface GetRaysOnPlaneUseCase {
    fun execute(): StateFlow<List<Ray>>
}
