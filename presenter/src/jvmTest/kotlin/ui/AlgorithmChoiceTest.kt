package ui

import AllAlgorithms
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import repository.PathRepository
import viewModel.Movement

/** The panel when more than one algorithm is ready. */
internal class AlgorithmChoiceTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = TestApp(rule) { single<PathRepository> { AllAlgorithms(get()) } }

    private fun control(text: String, role: Role) =
        rule.onNode(hasText(text) and SemanticsMatcher.expectValue(SemanticsProperties.Role, role))

    private fun card(title: String) = control(title, Role.RadioButton)

    @Test
    fun `GIVEN a drive WHEN another card is clicked THEN it is chosen and the robot drives on`() {
        rule.setContent { app.window.start() }
        app.viewModel.setGoal("0", "15")
        app.viewModel.toggleMoveToGoal()
        app.waitABit()
        control("Path", Role.Button).performClick()

        card("D* Lite").performClick()

        assertTrue(app.waitABit() > 0)
        card("D* Lite").assertIsSelected()
        card("A*").assertIsNotSelected()
        assertTrue(app.state.movement == Movement.MOVING && app.state.plannedPath.isNotEmpty())
        rule.onNodeWithText("D* Lite, ", substring = true, useUnmergedTree = true).assertExists()
    }
}
