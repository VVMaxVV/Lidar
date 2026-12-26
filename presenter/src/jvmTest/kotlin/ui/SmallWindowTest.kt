package ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import di.dataModule
import di.domainModule
import di.presenterModule
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.java.KoinJavaComponent.get

internal class SmallWindowTest {
    @get:Rule
    val rule = createComposeRule()

    @Before
    fun setUp() {
        startKoin { modules(dataModule(), domainModule(), presenterModule()) }
    }

    @After
    fun tearDown() = stopKoin()

    private fun showVerySmallWindow() = rule.setContent {
        // What is inside the frame of the window on 1366x768 at 150%
        Box(Modifier.requiredSize(895.dp, 425.dp)) {
            get<MainWindow>(MainWindow::class.java).start()
        }
    }

    @Test
    fun `the last control of every column can be scrolled to on a very small screen`() {
        showVerySmallWindow()

        listOf("Set goal by coordinate", "Set fourth sample location", "Set config").forEach {
            rule.onNodeWithText(it, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `button labels wrap only between words on a very small screen`() {
        showVerySmallWindow()

        listOf("Hide trajectory", "Clear trajectory").forEach { label ->
            val results = mutableListOf<TextLayoutResult>()
            rule.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
                .config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            val layout = results.single()
            val lines = (0 until layout.lineCount).map {
                label.substring(layout.getLineStart(it), layout.getLineEnd(it))
            }
            assertTrue("'$label' is shown as $lines", lines.flatMap { it.trim().split(' ') } == label.split(' '))
        }
    }
}
