package ui

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import di.dataModule
import di.domainModule
import di.presenterModule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import viewModel.SimulatorViewModel
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** The real window of the [rule] with the real application behind it, the simulation runs in virtual time. */
internal class TestApp(private val rule: ComposeContentTestRule, overrides: Module.() -> Unit = {}) {
    private val scheduler = TestCoroutineScheduler()
    private val koin = koinApplication {
        modules(
            dataModule(),
            domainModule(),
            presenterModule(),
            module {
                single<TimeSource> { scheduler.timeSource }
                single<CoroutineDispatcher> { StandardTestDispatcher(scheduler) }
                overrides()
            },
        )
    }.koin
    val window = koin.get<MainWindow>()
    val viewModel = koin.get<SimulatorViewModel>()
    val state get() = viewModel.state.value
    private val y get() = state.position?.currentCoordinates?.y ?: 0.0

    /** Shows what has been changed, but the time stands still, and the robot too. */
    fun refresh() {
        repeat(3) {
            rule.waitForIdle()
            scheduler.runCurrent()
        }
        rule.waitForIdle()
    }

    /** Returns how far the robot goes along Y in the meantime. */
    fun waitABit(): Double {
        rule.waitForIdle()
        scheduler.runCurrent()
        val before = y
        scheduler.advanceTimeBy(300.milliseconds)
        scheduler.runCurrent()
        rule.waitForIdle()
        return y - before
    }
}
