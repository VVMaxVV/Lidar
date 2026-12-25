package di

import factory.RaysFactory
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import service.LidarScanner
import useCase.ClearTrajectoryUseCase
import useCase.GetCurrentPositionUseCase
import useCase.GetGoalPointUseCase
import useCase.GetLocationsUseCase
import useCase.GetNearestObstaclesUseCase
import useCase.GetObstaclesAroundUseCase
import useCase.GetPathUseCase
import useCase.GetScanResultUseCase
import useCase.GetTrajectoryUseCase
import useCase.GetUiRaysUseCase
import useCase.IsMovePossibleUseCase
import useCase.MoveToGoalUseCase
import useCase.MoveUseCase
import useCase.ScanUseCase
import useCase.SetCurrentPositionUseCase
import useCase.SetGoalPointUseCase
import useCase.SetSampleLocationUseCase
import useCase.SetupLidarConfigurationUseCase
import useCase.impl.ClearTrajectoryUseCaseImpl
import useCase.impl.GetCurrentPositionUseCaseImpl
import useCase.impl.GetGoalPointUseCaseImpl
import useCase.impl.GetLidarUiRaysUseCaseImpl
import useCase.impl.GetLocationsUseCaseImpl
import useCase.impl.GetNearestObstaclesUseCaseImpl
import useCase.impl.GetObstaclesAroundUseCaseImpl
import useCase.impl.GetPathUseCaseImpl
import useCase.impl.GetScanResultUseCaseImpl
import useCase.impl.GetTrajectoryUseCaseImpl
import useCase.impl.IsMovePossibleUseCaseImpl
import useCase.impl.MoveToGoalUseCaseImpl
import useCase.impl.MoveUseCaseImpl
import useCase.impl.ScanUseCaseImpl
import useCase.impl.SetCurrentPositionUseCaseImpl
import useCase.impl.SetGoalPointUseCaseImpl
import useCase.impl.SetSampleLocationUseCaseImpl
import useCase.impl.SetupLidarConfigurationUseCaseImpl

internal fun useCaseModule() = module {
    singleOf(::RaysFactory)
    singleOf(::LidarScanner)
    singleOf(::ScanUseCaseImpl) bind ScanUseCase::class
    singleOf(::GetScanResultUseCaseImpl) bind GetScanResultUseCase::class
    singleOf(::GetLidarUiRaysUseCaseImpl) bind GetUiRaysUseCase::class
    singleOf(::SetupLidarConfigurationUseCaseImpl) bind SetupLidarConfigurationUseCase::class
    singleOf(::SetCurrentPositionUseCaseImpl) bind SetCurrentPositionUseCase::class
    singleOf(::GetNearestObstaclesUseCaseImpl) bind GetNearestObstaclesUseCase::class
    singleOf(::GetPathUseCaseImpl) bind GetPathUseCase::class
    singleOf(::GetObstaclesAroundUseCaseImpl) bind GetObstaclesAroundUseCase::class
    singleOf(::GetCurrentPositionUseCaseImpl) bind GetCurrentPositionUseCase::class
    singleOf(::SetGoalPointUseCaseImpl) bind SetGoalPointUseCase::class
    singleOf(::GetGoalPointUseCaseImpl) bind GetGoalPointUseCase::class
    singleOf(::IsMovePossibleUseCaseImpl) bind IsMovePossibleUseCase::class
    singleOf(::MoveUseCaseImpl) bind MoveUseCase::class
    singleOf(::MoveToGoalUseCaseImpl) bind MoveToGoalUseCase::class
    singleOf(::GetTrajectoryUseCaseImpl) bind GetTrajectoryUseCase::class
    singleOf(::ClearTrajectoryUseCaseImpl) bind ClearTrajectoryUseCase::class
    singleOf(::GetLocationsUseCaseImpl) bind GetLocationsUseCase::class
    singleOf(::SetSampleLocationUseCaseImpl) bind SetSampleLocationUseCase::class
}
