package useCase

/** Looks around from the current position, publishes the result and adds the detections to the known map. */
interface ScanUseCase {
    suspend fun execute()
}
