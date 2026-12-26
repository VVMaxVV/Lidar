package di

import factory.AStarPathFactory
import factory.DStarLitePlannerFactory
import factory.FullSearchPlannerFactory
import factory.ObstaclesFactory
import factory.PathFactories
import model.PathAlgorithm
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal fun factoryModule() = module {
    singleOf(::ObstaclesFactory)
    singleOf(::AStarPathFactory)
    single {
        PathFactories(
            mapOf(
                PathAlgorithm.A_STAR to FullSearchPlannerFactory(get<AStarPathFactory>()),
                PathAlgorithm.D_STAR_LITE to DStarLitePlannerFactory(),
            ),
        )
    }
}
