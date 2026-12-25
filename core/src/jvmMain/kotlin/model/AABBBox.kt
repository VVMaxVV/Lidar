package model

data class AABBBox(val firstPoint: Point, val secondPoint: Point) {
    companion object {
        /** The smallest box that holds all [points]. */
        fun around(points: List<Point>) = AABBBox(
            Point(points.minOf { it.x }, points.maxOf { it.y }),
            Point(points.maxOf { it.x }, points.minOf { it.y }),
        )
    }
}
