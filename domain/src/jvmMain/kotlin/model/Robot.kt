package model

object Robot {
    /**
     * Space the robot needs around its centre.
     *
     * It is below half a cell: the path search works with whole cells, so its paths stay half a cell
     * away from everything seen, and a gap of one free cell is still wide enough.
     */
    const val RADIUS = 0.4

    /** Distance that planned ways keep from everything seen: a detection makes the whole cell around it a wall. */
    const val CLEARANCE = 0.5

    /** The highest speed, in units per second. */
    const val SPEED = 10.0

    /** The highest speed of a turn, in degrees per second. */
    const val ANGULAR_SPEED = 180.0
}
