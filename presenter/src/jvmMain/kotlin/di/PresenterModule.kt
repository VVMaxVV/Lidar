package di

import org.koin.dsl.module

fun presenterModule() = module {
    includes(
        mapperModule(),
        viewModelModule(),
    )
}
