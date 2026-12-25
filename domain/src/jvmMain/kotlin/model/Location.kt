package model

/** A map the robot drives in. [name] is shown on the button, the robot is put at [start]. */
data class Location(val name: String, val walls: List<Line>, val start: Position)
