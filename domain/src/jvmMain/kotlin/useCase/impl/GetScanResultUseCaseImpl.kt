package useCase.impl

import kotlinx.coroutines.flow.StateFlow
import model.ScanResult
import repository.LidarDataRepository
import useCase.GetScanResultUseCase

internal class GetScanResultUseCaseImpl(private val lidarDataRepository: LidarDataRepository) : GetScanResultUseCase {
    override fun execute(): StateFlow<ScanResult> = lidarDataRepository.getScanResult()
}
