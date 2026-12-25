package repository

import kotlinx.coroutines.flow.StateFlow
import model.LidarConfiguration
import model.ScanResult

interface LidarDataRepository {
    fun getConfiguration(): StateFlow<LidarConfiguration?>
    fun setConfiguration(configuration: LidarConfiguration)

    /** The last scan; empty until there is one. */
    fun getScanResult(): StateFlow<ScanResult>
    fun setScanResult(result: ScanResult)
}
