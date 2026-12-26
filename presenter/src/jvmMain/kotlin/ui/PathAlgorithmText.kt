package ui

import model.PathAlgorithm

internal val PathAlgorithm.title: String
    get() = when (this) {
        PathAlgorithm.A_STAR -> "A*"
        PathAlgorithm.D_STAR_LITE -> "D* Lite"
    }

internal val PathAlgorithm.about: String
    get() = when (this) {
        // Not "shortest": it goes a longer way to save turns
        PathAlgorithm.A_STAR -> "Fastest, aims at the goal"
        PathAlgorithm.D_STAR_LITE -> "Repairs the path on the go"
    }
