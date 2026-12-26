package ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import model.Line
import model.Location
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Test
import viewModel.SimulatorState

/** Two pixels per world unit. */
private const val SIZE = 200

internal class MiniMapTest {
    private val state = SimulatorState(
        position = Position(Point(0, 0), TiltAngle.ofDegrees(0.0)),
        goal = Point(20, 20),
        trajectory = listOf(Point(-20, 0)),
        plannedPath = listOf(Point(20, 0), Point(20, 20)),
    )

    private fun colorsOf(state: SimulatorState, vararg points: Point): List<Color> {
        val scene = ImageComposeScene(SIZE, SIZE, Density(1f)) { MiniMap(state) }
        try {
            val pixels = scene.render().use { it.toComposeImageBitmap().toPixelMap() }
            return points.map { pixels[(SIZE / 2 + it.x * 2).toInt(), (SIZE / 2 - it.y * 2).toInt()] }
        } finally {
            scene.close()
        }
    }

    @Test
    fun `the planned path goes from the robot to the goal under both markers`() {
        val colors = colorsOf(state, Point(-10, 0), Point(0, 0), Point(10, 0), Point(20, 10), Point(20, 20))

        assertEquals(listOf(Color.Blue, Color.Green, Color.Yellow, Color.Yellow, Color.Red), colors)
    }

    @Test
    fun `the planned path is shown without the trajectory`() {
        val colors = colorsOf(state.copy(isTrajectoryVisible = false), Point(-10, 0), Point(10, 0))

        assertEquals(listOf(Color.Black, Color.Yellow), colors)
    }

    @Test
    fun `nothing is shown in front of the robot without a planned path`() {
        assertEquals(listOf(Color.Black), colorsOf(state.copy(plannedPath = emptyList()), Point(10, 0)))
    }

    private fun room(size: Int): Location {
        val corners = listOf(Point(-size, -size), Point(-size, size), Point(size, size), Point(size, -size))
        val walls = corners.indices.map { Line(corners[it], corners[(it + 1) % corners.size]) }
        return Location("room", walls, Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
    }

    @Test
    fun `a small location is shown in the usual scale`() {
        val colors = colorsOf(SimulatorState(location = room(20)), Point(-20, 0), Point(0, 20), Point(-23, 0))

        assertEquals(listOf(Color.White, Color.White, Color.Black), colors)
    }

    @Test
    fun `all walls of a large location are shown with a margin`() {
        val large = SimulatorState(location = room(90))

        // 90 of the 94.5 units shown is the same place as 47.6 of the usual 50
        val walls = colorsOf(large, Point(-47.5, 0.0), Point(47.5, 0.0), Point(0.0, 47.5), Point(0.0, -47.5))
        assertEquals(List(4) { Color.White }, walls)
        assertEquals(List(2) { Color.Black }, colorsOf(large, Point(-49.5, 0.0), Point(0.0, 45.0)))
    }

    @Test
    fun `another location changes the scale of the same map`() {
        val shown = mutableStateOf(SimulatorState(location = room(90)))
        val scene = ImageComposeScene(SIZE, SIZE, Density(1f)) { MiniMap(shown.value) }
        try {
            scene.render().close()

            shown.value = SimulatorState(location = room(20))

            val pixels = scene.render(1).use { it.toComposeImageBitmap().toPixelMap() }
            assertEquals(Color.White, pixels[SIZE / 2 - 40, SIZE / 2])
        } finally {
            scene.close()
        }
    }
}
