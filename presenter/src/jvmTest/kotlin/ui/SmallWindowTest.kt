package ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import di.dataModule
import di.domainModule
import di.presenterModule
import org.junit.After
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

    @Test
    fun `the last control of every column can be scrolled to on a very small screen`() {
        rule.setContent {
            // What is inside the frame of the window on 1366x768 at 150%
            Box(Modifier.requiredSize(895.dp, 425.dp)) {
                get<MainWindow>(MainWindow::class.java).start()
            }
        }

        listOf("Set goal by coordinate", "Set third sample location", "Set config").forEach {
            rule.onNodeWithText(it, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        }
    }
}
