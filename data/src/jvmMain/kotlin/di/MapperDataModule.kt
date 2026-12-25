package di

import mapper.PointMapper
import org.koin.dsl.module

internal val mapperDataModule = module {
    single { PointMapper() }
}
