package util

internal const val CHUNK_SIZE = 10

/** Hides the noise of trigonometry: a coordinate like 0.4999999999999999 is meant to be 0.5. */
const val COORDINATE_TOLERANCE = 1e-6
