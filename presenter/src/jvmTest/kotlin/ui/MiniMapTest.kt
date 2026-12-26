package ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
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
}
