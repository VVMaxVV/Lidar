package ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import model.Line
import model.Location
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import repository.LocationRepository

/** The Map panel with own locations. */
internal class LocationCardsTest {
    @get:Rule
    val rule = createComposeRule()

    private val own = listOf("short", "the warehouse with a very long name of several lines", "last").map {
        Location(it, listOf(Line(Point(-20, -20), Point(-20, 20))), Position(Point(0, 0), TiltAngle.ofDegrees(0.0)))
    }

    private val app = TestApp(rule) {
        single<LocationRepository> {
            object : LocationRepository {
                override fun getLocations() = own
            }
        }
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun card(location: Location) =
        rule.onNode(hasText(location.name) and hasRole(Role.RadioButton)).fetchSemanticsNode().boundsInRoot

    @Test
    fun `GIVEN one long name THEN the cards of its row are equally high and the others are not changed`() {
        rule.setContent { app.window.start() }
        app.waitABit()
        val isRailButton = SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)
        rule.onNode(hasText("Map") and hasRole(Role.Button) and isRailButton).performClick()

        val (short, long, last) = own.map(::card)

        assertEquals(long.top, short.top, 0f)
        assertEquals(long.height, short.height, 0f)
        assertTrue("$long is not higher than $last", long.height > last.height)
        // Alone in its row
        assertEquals(short.width, last.width, 1f)
    }
}
