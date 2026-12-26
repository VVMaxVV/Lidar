package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ui.theme.LightColors
import viewModel.SimulatorState

private const val SIZE = 296

/** Four pixels per world unit: 48 pixels on every side are left for the labels. */
private const val SCALE = 4
private val colors = LightColors

internal class MapCanvasTest {
    private val state = SimulatorState(
        position = Position(Point(0, 0), TiltAngle.ofDegrees(0.0)),
        goal = Point(20, 20),
        trajectory = listOf(Point(-20, 0)),
        plannedPath = listOf(Point(20, 0), Point(20, 20)),
        location = room(25),
    )

    private fun colorsOf(state: SimulatorState, vararg points: Point, cells: List<Point> = emptyList()): List<Color> {
        val scene = ImageComposeScene(SIZE, SIZE, Density(1f)) {
            Box(Modifier.background(colors.surface)) { MapCanvas(state, Modifier.fillMaxSize(), cells) }
        }
        try {
            val pixels = scene.render().use { it.toComposeImageBitmap().toPixelMap() }
            return points.map { pixels[(SIZE / 2 + it.x * SCALE).toInt(), (SIZE / 2 - it.y * SCALE).toInt()] }
        } finally {
            scene.close()
        }
    }

    /** The dashed path covers some of these points and leaves others free. */
    private fun isPlanShown(state: SimulatorState): Boolean {
        val way = (12..64).map { Point(it / 4.0, 0.0) }
        val shown = colorsOf(state, *way.toTypedArray()).count { it == colors.goal }
        return shown > way.size / 4
    }

    @Test
    fun `the trajectory, the robot and the goal are on their places`() {
        assertEquals(
            listOf(colors.accent, colors.accent, colors.goal, colors.ink),
            colorsOf(state, Point(-11, 0), Point(0, 0), Point(20, 20), Point(25, 12)),
        )
    }

    @Test
    fun `the planned path is shown without the trajectory`() {
        val hidden = state.copy(isTrajectoryVisible = false)

        assertTrue(isPlanShown(state))
        assertTrue(isPlanShown(hidden))
        assertEquals(listOf(colors.surface), colorsOf(hidden, Point(-11.0, 0.5)))
    }

    @Test
    fun `the planned path can be hidden`() = assertFalse(isPlanShown(state.copy(isPlannedPathVisible = false)))

    @Test
    fun `the explored cells are shown under the walls when they are switched on`() {
        // Between the lines of the grid, another cell further and a wall
        val points = arrayOf(Point(-12, 12), Point(-12, 7), Point(25, 12))
        val cells = listOf(Point(-12, 12), Point(25, 12))
        val shown = state.copy(areExploredCellsVisible = true)

        assertEquals(listOf(colors.surface, colors.surface, colors.ink), colorsOf(state, *points, cells = cells))
        val (cell, free, wall) = colorsOf(shown, *points, cells = cells)

        assertEquals(listOf(colors.surface, colors.ink), listOf(free, wall))
        val expected = colors.muted.copy(alpha = 0.2f).compositeOver(colors.surface)
        listOf(cell.red - expected.red, cell.green - expected.green, cell.blue - expected.blue).forEach {
            assertEquals(0f, it, 0.01f)
        }
    }

    @Test
    fun `nothing is shown in front of the robot without a planned path`() =
        assertFalse(isPlanShown(state.copy(plannedPath = emptyList())))

    /** The border of the arrow is smooth, so its color is not exact there. */
    private fun isRobotAt(state: SimulatorState, point: Point) = colorsOf(state, point).single().red < 0.5f

    @Test
    fun `the robot shows where it looks`() {
        // The front of the arrow is long, its back is cut out
        val ahead = Point(0.0, 1.25)
        val left = Point(-1.25, 0.0)
        val alone = state.copy(trajectory = emptyList(), plannedPath = emptyList())
        assertTrue(isRobotAt(alone, ahead))
        assertFalse(isRobotAt(alone, left))

        val turned = alone.copy(position = Position(Point(0, 0), TiltAngle.ofDegrees(90.0)))

        assertTrue(isRobotAt(turned, left))
        assertFalse(isRobotAt(turned, ahead))
    }

    @Test
    fun `another location changes the scale of the same map`() {
        val shown = mutableStateOf(SimulatorState(location = room(90)))
        val scene = ImageComposeScene(SIZE, SIZE, Density(1f)) { MapCanvas(shown.value, Modifier.fillMaxSize()) }
        try {
            scene.render().close()

            shown.value = SimulatorState(location = room(10))

            // Both fill the map up to the margins
            val pixels = scene.render(1).use { it.toComposeImageBitmap().toPixelMap() }
            assertEquals(colors.ink, pixels[48, SIZE / 2 + 30])
            assertNotEquals(colors.ink, pixels[SIZE / 2, SIZE / 2 + 30])
        } finally {
            scene.close()
        }
    }
}
