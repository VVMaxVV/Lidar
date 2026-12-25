package di

import factory.ObstaclesFactory
import factory.PathFactory
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal fun factoryModule() = module {
    singleOf(::ObstaclesFactory)
    singleOf(::PathFactory)
}
