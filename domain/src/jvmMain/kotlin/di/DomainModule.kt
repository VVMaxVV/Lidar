package di

import org.koin.dsl.module

fun domainModule() = module {
    includes(
        useCaseModule(),
    )
}
