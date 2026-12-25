package di

import mapper.DistanceToCollisionMapper
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal fun mapperModule() = module {
    singleOf(::DistanceToCollisionMapper)
}
