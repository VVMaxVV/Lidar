package useCase

import kotlinx.coroutines.flow.StateFlow
import model.ScanResult

interface GetScanResultUseCase {
    fun execute(): StateFlow<ScanResult>
}
