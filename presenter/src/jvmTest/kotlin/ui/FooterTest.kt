package ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import viewModel.Movement
import viewModel.PathAlgorithm

internal class FooterTest {
    @get:Rule
    val rule = createComposeRule()

    private val position = Position(Point(1, 1), TiltAngle.ofDegrees(90.0))

    @Test
    fun `GIVEN a planned path THEN its length is counted from the robot`() =
        assertEquals("A*, 9 m", pathText(PathAlgorithm.A_STAR, position, listOf(Point(4, 5), Point(4.0, 1.4))))

    @Test
    fun `GIVEN no planned path or no robot THEN there is no length`() {
        assertEquals("—", pathText(PathAlgorithm.A_STAR, position, emptyList()))
        assertEquals("—", pathText(PathAlgorithm.A_STAR, null, listOf(Point(4, 5))))
    }

    @Test
    fun `GIVEN a robot without a goal THEN its place and the clockwise angle are shown`() {
        rule.setContent { Footer(position, null, emptyList(), PathAlgorithm.A_STAR, Movement.STOPPED) {} }

        listOf("270°", "Not set", "—", "Go to goal").forEach {
            rule.onNodeWithText(it, useUnmergedTree = true).assertExists()
        }
    }
}
