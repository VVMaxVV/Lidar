package model

data class AABBBox(val firstPoint: Point, val secondPoint: Point) {
    /** The same box with [margin] more on every side. */
    fun widenedBy(margin: Double) = AABBBox(firstPoint.movedBy(-margin, margin), secondPoint.movedBy(margin, -margin))

    companion object {
        /** The smallest box that holds all [points]. */
        fun around(points: List<Point>) = AABBBox(
            Point(points.minOf { it.x }, points.maxOf { it.y }),
            Point(points.maxOf { it.x }, points.minOf { it.y }),
        )
    }
}
