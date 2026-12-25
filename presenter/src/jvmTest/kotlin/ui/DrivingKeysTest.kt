package ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import di.dataModule
import di.domainModule
import di.presenterModule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import viewModel.Movement
import viewModel.SimulatorViewModel
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** Keys pressed in the real window. The simulation runs in virtual time. */
@OptIn(ExperimentalTestApi::class)
internal class DrivingKeysTest {
    @get:Rule
    val rule = createComposeRule()

    private val scheduler = TestCoroutineScheduler()
    private val koin = koinApplication {
        modules(
            dataModule(),
            domainModule(),
            presenterModule(),
            module {
                single<TimeSource> { scheduler.timeSource }
                single<CoroutineDispatcher> { StandardTestDispatcher(scheduler) }
            },
        )
    }.koin
    private val viewModel = koin.get<SimulatorViewModel>()
    private val y get() = viewModel.state.value.position!!.currentCoordinates.y

    private var isWindowActive by mutableStateOf(true)

    @Before
    fun setUp() {
        val window = object : WindowInfo {
            override val isWindowFocused get() = isWindowActive
        }
        rule.setContent {
            CompositionLocalProvider(LocalWindowInfo provides window) { koin.get<MainWindow>().start() }
        }
        waitABit()
    }

    /** Returns how far the robot goes in the meantime. */
    private fun waitABit(): Double {
        rule.waitForIdle()
        scheduler.runCurrent()
        val before = viewModel.state.value.position?.currentCoordinates?.y ?: 0.0
        scheduler.advanceTimeBy(300.milliseconds)
        scheduler.runCurrent()
        rule.waitForIdle()
        return y - before
    }

    private fun down(key: Key) = rule.onNodeWithTag("lidar").performKeyInput { keyDown(key) }

    private fun up(key: Key) = rule.onNodeWithTag("lidar").performKeyInput { keyUp(key) }

    @Test
    fun `GIVEN held key THEN the robot drives until the key is up`() {
        down(Key.W)
        assertTrue(waitABit() > 2)

        up(Key.W)
        waitABit()

        assertEquals(0.0, waitABit(), 0.0)
    }

    @Test
    fun `GIVEN held key WHEN a text field gets the focus THEN the robot stops and typing does not move it`() {
        down(Key.W)
        waitABit()

        rule.onAllNodes(hasSetTextAction())[0].performClick()
        assertEquals(0.0, waitABit(), 0.0)
        up(Key.W)

        rule.onAllNodes(hasSetTextAction())[0].performKeyInput { keyDown(Key.S) }
        assertEquals(0.0, waitABit(), 0.0)

        // From one part with text fields to the other
        rule.onAllNodes(hasSetTextAction())[2].performClick()
        rule.onAllNodes(hasSetTextAction())[2].performKeyInput { keyDown(Key.W) }
        assertEquals(0.0, waitABit(), 0.0)
        rule.onAllNodes(hasSetTextAction())[2].performKeyInput { keyUp(Key.W) }

        rule.onNodeWithTag("map").performClick()
        down(Key.W)
        assertTrue(waitABit() > 2)
        up(Key.W)
    }

    @Test
    fun `GIVEN buttons of the parameters clicked THEN the keys still drive the robot`() {
        for (button in listOf(
            rule.onNodeWithText("Set config"),
            rule.onNodeWithContentDescription("Increment Number of sectors"),
        )) {
            button.performClick()
            waitABit()

            down(Key.S)
            assertTrue(waitABit() < -2)
            up(Key.S)
            waitABit()
        }
    }

    @Test
    fun `GIVEN held key WHEN another window becomes active THEN the robot stops`() {
        down(Key.W)
        waitABit()

        isWindowActive = false
        rule.waitForIdle()

        assertEquals(0.0, waitABit(), 0.0)
        isWindowActive = true
        assertEquals(0.0, waitABit(), 0.0)
        // The key works again when it is pressed again
        up(Key.W)
        down(Key.W)
        assertTrue(waitABit() > 2)
        up(Key.W)
    }

    @Test
    fun `GIVEN autopilot started with its button WHEN a key is pressed THEN the robot obeys the key`() {
        viewModel.setGoal("0", "15")
        rule.onNodeWithText("Start move").performClick()
        assertTrue(waitABit() > 1)
        rule.onNodeWithText("Stop move").assertExists()

        down(Key.S)
        assertTrue(waitABit() < -2)

        assertEquals(Movement.STOPPED, viewModel.state.value.movement)
        rule.onNodeWithText("Start move").assertExists()
        up(Key.S)
    }
}
