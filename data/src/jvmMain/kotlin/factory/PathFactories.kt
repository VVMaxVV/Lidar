package factory

import model.PathAlgorithm

/** Every algorithm that is implemented. Only these can be selected. */
internal class PathFactories(private val factories: Map<PathAlgorithm, PathPlannerFactory>) {
    val algorithms: Set<PathAlgorithm> get() = factories.keys

    operator fun get(algorithm: PathAlgorithm): PathPlannerFactory =
        requireNotNull(factories[algorithm]) { "$algorithm is not implemented" }
}
