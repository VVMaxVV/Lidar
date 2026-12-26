package ui

import OnlyAStar
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import model.PathAlgorithm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import repository.PathRepository
import viewModel.Movement

internal class AlgorithmChoiceTest {
    @get:Rule
    val rule = createComposeRule()

    private fun control(text: String, role: Role) =
        rule.onNode(hasText(text) and SemanticsMatcher.expectValue(SemanticsProperties.Role, role))

    private fun card(title: String) = control(title, Role.RadioButton)

    @Test
    fun `GIVEN an algorithm that is not ready THEN neither the mouse nor the keyboard can choose it`() {
        val app = TestApp(rule) { single<PathRepository> { OnlyAStar(get()) } }
        rule.setContent { app.window.start() }
        app.waitABit()
        control("Path", Role.Button).performClick()
        val notReady = card("D* Lite").assertIsNotEnabled().assertIsNotSelected().assertTextContains("Not ready yet")

        notReady.performClick()
        app.waitABit()
        notReady.assertIsNotSelected()

        // The next stop after A* is behind the card
        card("A*").requestFocus()
        rule.onRoot().performKeyInput { pressKey(Key.Tab) }
        rule.onNode(hasText("Planned path") and isToggleable()).assertIsFocused()
        assertEquals(PathAlgorithm.A_STAR, app.state.algorithm)
    }

    @Test
    fun `GIVEN a drive WHEN another card is clicked THEN it is chosen and the robot drives on`() {
        val app = TestApp(rule)
        rule.setContent { app.window.start() }
        app.viewModel.setGoal("0", "15")
        app.viewModel.toggleMoveToGoal()
        app.waitABit()
        control("Path", Role.Button).performClick()

        card("D* Lite").assertIsEnabled().assertIsNotSelected().performClick()

        assertTrue(app.waitABit() > 0)
        card("D* Lite").assertIsSelected()
        card("A*").assertIsNotSelected()
        rule.onNodeWithText("Not ready yet", useUnmergedTree = true).assertDoesNotExist()
        assertTrue(app.state.movement == Movement.MOVING && app.state.plannedPath.isNotEmpty())
        rule.onNodeWithText("D* Lite, ", substring = true, useUnmergedTree = true).assertExists()
    }
}
