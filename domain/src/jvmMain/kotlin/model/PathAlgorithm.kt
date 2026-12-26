package model

/** How the autopilot looks for a path. Not all of them have to be implemented, the path repository knows which are. */
enum class PathAlgorithm {
    A_STAR,
    D_STAR_LITE,
    ;

    companion object {
        val DEFAULT = A_STAR
    }
}
