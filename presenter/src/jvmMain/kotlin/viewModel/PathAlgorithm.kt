package viewModel

/** How the autopilot looks for a path, the user chooses one of them. */
internal enum class PathAlgorithm(val title: String, val about: String) {
    // Not "shortest": it goes a longer way to save turns
    A_STAR("A*", "Fastest, aims at the goal"),
}
