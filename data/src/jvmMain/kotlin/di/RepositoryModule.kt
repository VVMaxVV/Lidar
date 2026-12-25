package di

import org.koin.dsl.module
import repository.CurrentPositionRepository
import repository.CurrentPositionRepositoryImpl
import repository.GoalPointRepository
import repository.LidarDataRepository
import repository.LidarDataRepositoryImpl
import repository.ObstaclesRepository
import repository.ObstaclesRepositoryImpl
import repository.PathRepository
import repository.PathRepositoryImpl
import repository.TrajectoryRepository
import repository.TrajectoryRepositoryImpl

internal val repositoryModule = module {
    single<ObstaclesRepository> { ObstaclesRepositoryImpl(get()) }
    single<LidarDataRepository> { LidarDataRepositoryImpl() }
    single<PathRepository> { PathRepositoryImpl(get()) }
    single<CurrentPositionRepository> { CurrentPositionRepositoryImpl() }
    single<GoalPointRepository> { get<PathRepository>() as PathRepositoryImpl }
    single<TrajectoryRepository> { TrajectoryRepositoryImpl() }
}
