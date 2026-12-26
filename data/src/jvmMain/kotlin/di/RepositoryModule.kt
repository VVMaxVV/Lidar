package di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import repository.CurrentPositionRepository
import repository.CurrentPositionRepositoryImpl
import repository.GoalPointRepository
import repository.GoalPointRepositoryImpl
import repository.LidarDataRepository
import repository.LidarDataRepositoryImpl
import repository.LocationRepository
import repository.LocationRepositoryImpl
import repository.ObstaclesRepository
import repository.ObstaclesRepositoryImpl
import repository.PathRepository
import repository.PathRepositoryImpl
import repository.PlannedPathRepository
import repository.PlannedPathRepositoryImpl
import repository.TrajectoryRepository
import repository.TrajectoryRepositoryImpl

internal fun repositoryModule() = module {
    singleOf(::CurrentPositionRepositoryImpl) bind CurrentPositionRepository::class
    singleOf(::GoalPointRepositoryImpl) bind GoalPointRepository::class
    singleOf(::LidarDataRepositoryImpl) bind LidarDataRepository::class
    singleOf(::LocationRepositoryImpl) bind LocationRepository::class
    singleOf(::ObstaclesRepositoryImpl) bind ObstaclesRepository::class
    singleOf(::PathRepositoryImpl) bind PathRepository::class
    singleOf(::PlannedPathRepositoryImpl) bind PlannedPathRepository::class
    singleOf(::TrajectoryRepositoryImpl) bind TrajectoryRepository::class
}
