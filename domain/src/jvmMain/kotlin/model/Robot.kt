package model

object Robot {
    /**
     * Space the robot needs around its centre.
     *
     * It is below half a cell: the path search works with whole cells, so its paths stay half a cell
     * away from everything seen, and a gap of one free cell is still wide enough.
     */
    const val RADIUS = 0.4
}
