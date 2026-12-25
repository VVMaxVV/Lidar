package useCase

import model.RayTracingConfiguration

interface SetupRayTracingConfigurationUseCase {
    suspend fun execute(rayTracingConfiguration: RayTracingConfiguration)
}
