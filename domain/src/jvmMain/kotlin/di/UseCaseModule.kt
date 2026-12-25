package di

import factory.RaysFactory
import org.koin.dsl.module
import service.LidarScanner
import useCase.ClearTrajectoryUseCase
import useCase.GetCurrentPositionUseCase
import useCase.GetGoalPointUseCase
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

internal val useCaseModule = module {
    single { RaysFactory() }
    single { LidarScanner(get()) }
    single<ScanUseCase> { ScanUseCaseImpl(get(), get(), get(), get(), get()) }
    single<GetScanResultUseCase> { GetScanResultUseCaseImpl(get()) }
    single<GetUiRaysUseCase> { GetLidarUiRaysUseCaseImpl(get()) }
    single<SetupLidarConfigurationUseCase> { SetupLidarConfigurationUseCaseImpl(get(), get()) }
    single<SetCurrentPositionUseCase> { SetCurrentPositionUseCaseImpl(get(), get()) }
    single<GetNearestObstaclesUseCase> { GetNearestObstaclesUseCaseImpl(get()) }
    single<GetPathUseCase> { GetPathUseCaseImpl(get()) }
    single<GetObstaclesAroundUseCase> { GetObstaclesAroundUseCaseImpl(get(), get()) }
    single<GetCurrentPositionUseCase> { GetCurrentPositionUseCaseImpl(get()) }
    single<SetGoalPointUseCase> { SetGoalPointUseCaseImpl(get()) }
    single<GetGoalPointUseCase> { GetGoalPointUseCaseImpl(get()) }
    single<IsMovePossibleUseCase> { IsMovePossibleUseCaseImpl(get(), get()) }
    single<MoveUseCase> { MoveUseCaseImpl(get(), get(), get(), get()) }
    single<MoveToGoalUseCase> { MoveToGoalUseCaseImpl(get(), get(), get(), get(), get(), get()) }
    single<GetTrajectoryUseCase> { GetTrajectoryUseCaseImpl(get()) }
    single<ClearTrajectoryUseCase> { ClearTrajectoryUseCaseImpl(get()) }
    single<SetSampleLocationUseCase> { SetSampleLocationUseCaseImpl(get(), get()) }
}
