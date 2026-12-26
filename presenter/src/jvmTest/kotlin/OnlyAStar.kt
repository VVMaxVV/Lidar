import di.dataModule
import di.domainModule
import kotlinx.coroutines.CoroutineDispatcher
import model.PathAlgorithm
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import repository.PathRepository

private fun realPaths(dispatcher: CoroutineDispatcher): PathRepository {
    val threads = module { single { dispatcher } }
    return koinApplication { modules(dataModule(), domainModule(), threads) }.koin.get()
}

/** As if A* were the only algorithm that is implemented. */
internal class OnlyAStar(dispatcher: CoroutineDispatcher) : PathRepository by realPaths(dispatcher) {
    override fun getAlgorithms() = setOf(PathAlgorithm.A_STAR)
    override fun setAlgorithm(algorithm: PathAlgorithm) = require(algorithm in getAlgorithms())
}
