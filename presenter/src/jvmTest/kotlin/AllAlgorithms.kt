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

/** Every algorithm can be selected here, but A* does the work of them all. */
internal class AllAlgorithms(dispatcher: CoroutineDispatcher) : PathRepository by realPaths(dispatcher) {
    private var selected = PathAlgorithm.DEFAULT
    private var revision = 0
    override fun getAlgorithms() = PathAlgorithm.entries.toSet()
    override fun getAlgorithm() = selected
    override fun setAlgorithm(algorithm: PathAlgorithm) {
        selected = algorithm
        revision++
    }
    override fun getAlgorithmRevision() = revision
}
