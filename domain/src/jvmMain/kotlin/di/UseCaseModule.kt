package di

import factory.RaysFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import service.CollisionDetector
import service.LidarScanner
import service.SimulationLoop
import service.Steering
import useCase.ClearTrajectoryUseCase
import useCase.DriveUseCase
import useCase.GetCurrentPositionUseCase
import useCase.GetExploredCellsUseCase
import useCase.GetGoalPointUseCase
import useCase.GetLocationsUseCase
import useCase.GetPathAlgorithmsUseCase
import useCase.GetPathUseCase
import useCase.GetPlannedPathUseCase
import useCase.GetScanResultUseCase
import useCase.GetTrajectoryUseCase
import useCase.GetUiRaysUseCase
import useCase.IsMovePossibleUseCase
import useCase.MoveToGoalUseCase
import useCase.MoveUseCase
import useCase.ScanUseCase
import useCase.SetCurrentPositionUseCase
import useCase.SetGoalPointUseCase
import useCase.SetPathAlgorithmUseCase
import useCase.SetSampleLocationUseCase
import useCase.SetupLidarConfigurationUseCase
import useCase.impl.ClearTrajectoryUseCaseImpl
import useCase.impl.DriveUseCaseImpl
import useCase.impl.GetCurrentPositionUseCaseImpl
import useCase.impl.GetExploredCellsUseCaseImpl
import useCase.impl.GetGoalPointUseCaseImpl
import useCase.impl.GetLidarUiRaysUseCaseImpl
import useCase.impl.GetLocationsUseCaseImpl
import useCase.impl.GetPathAlgorithmsUseCaseImpl
import useCase.impl.GetPathUseCaseImpl
import useCase.impl.GetPlannedPathUseCaseImpl
import useCase.impl.GetScanResultUseCaseImpl
import useCase.impl.GetTrajectoryUseCaseImpl
import useCase.impl.IsMovePossibleUseCaseImpl
import useCase.impl.MoveToGoalUseCaseImpl
import useCase.impl.MoveUseCaseImpl
import useCase.impl.ScanUseCaseImpl
import useCase.impl.SetCurrentPositionUseCaseImpl
import useCase.impl.SetGoalPointUseCaseImpl
import useCase.impl.SetPathAlgorithmUseCaseImpl
import useCase.impl.SetSampleLocationUseCaseImpl
import useCase.impl.SetupLidarConfigurationUseCaseImpl
import kotlin.time.TimeSource

internal fun useCaseModule() = module {
    singleOf(::RaysFactory)
    singleOf(::LidarScanner)
    singleOf(::CollisionDetector)
    singleOf(::Steering)
    singleOf(::SimulationLoop)
    // The clock of the simulation and the threads for commands and calculations, tests replace both.
    single<TimeSource> { TimeSource.Monotonic }
    single<CoroutineDispatcher> { Dispatchers.Default }
    singleOf(::ScanUseCaseImpl) bind ScanUseCase::class
    singleOf(::GetScanResultUseCaseImpl) bind GetScanResultUseCase::class
    singleOf(::GetLidarUiRaysUseCaseImpl) bind GetUiRaysUseCase::class
    singleOf(::SetupLidarConfigurationUseCaseImpl) bind SetupLidarConfigurationUseCase::class
    singleOf(::SetCurrentPositionUseCaseImpl) bind SetCurrentPositionUseCase::class
    singleOf(::GetPathUseCaseImpl) bind GetPathUseCase::class
    singleOf(::GetPathAlgorithmsUseCaseImpl) bind GetPathAlgorithmsUseCase::class
    singleOf(::SetPathAlgorithmUseCaseImpl) bind SetPathAlgorithmUseCase::class
    singleOf(::GetCurrentPositionUseCaseImpl) bind GetCurrentPositionUseCase::class
    singleOf(::SetGoalPointUseCaseImpl) bind SetGoalPointUseCase::class
    singleOf(::GetGoalPointUseCaseImpl) bind GetGoalPointUseCase::class
    singleOf(::IsMovePossibleUseCaseImpl) bind IsMovePossibleUseCase::class
    singleOf(::MoveUseCaseImpl) bind MoveUseCase::class
    singleOf(::DriveUseCaseImpl) bind DriveUseCase::class
    singleOf(::MoveToGoalUseCaseImpl) bind MoveToGoalUseCase::class
    singleOf(::GetTrajectoryUseCaseImpl) bind GetTrajectoryUseCase::class
    singleOf(::GetPlannedPathUseCaseImpl) bind GetPlannedPathUseCase::class
    singleOf(::GetExploredCellsUseCaseImpl) bind GetExploredCellsUseCase::class
    singleOf(::ClearTrajectoryUseCaseImpl) bind ClearTrajectoryUseCase::class
    singleOf(::GetLocationsUseCaseImpl) bind GetLocationsUseCase::class
    singleOf(::SetSampleLocationUseCaseImpl) bind SetSampleLocationUseCase::class
}
