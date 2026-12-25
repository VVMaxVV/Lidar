package repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import model.LidarConfiguration
import model.ScanResult

internal class LidarDataRepositoryImpl : LidarDataRepository {
    private val configuration = MutableStateFlow<LidarConfiguration?>(null)
    private val scanResult = MutableStateFlow(ScanResult())

    override fun getConfiguration(): StateFlow<LidarConfiguration?> = configuration

    override fun setConfiguration(configuration: LidarConfiguration) {
        this.configuration.value = configuration
    }

    override fun getScanResult(): StateFlow<ScanResult> = scanResult

    override fun setScanResult(result: ScanResult) {
        scanResult.value = result
    }
}
