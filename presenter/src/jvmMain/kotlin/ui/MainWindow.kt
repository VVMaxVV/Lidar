package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalWindowInfo
import model.Point
import ui.theme.DarkColors
import ui.theme.LidarTheme
import ui.theme.LightColors
import util.ui.Toast
import viewModel.SimulatorState
import viewModel.SimulatorViewModel

class MainWindow internal constructor(private val viewModel: SimulatorViewModel) {
    @Composable
    fun start() {
        // The only subscriptions to the view model, with the ones in exploredCells and in the Lidar panel.
        val state by viewModel.state.collectAsState()
        val message by viewModel.message.collectAsState()
        val layout = remember { WindowLayout() }
        val exploredCells = exploredCells(layout, state.areExploredCellsVisible)
        val goal = remember { GoalInput(viewModel) }
        LaunchedEffect(state.goal) { goal.follow(state.goal) }
        val focus = remember { FocusRequester() }
        val keys = remember { DrivingKeys(viewModel) }
        val takeFocus: () -> Unit = remember { { keys.keepDuring { focus.requestFocus() } } }
        // Another window gets the keys now, their release too.
        val window = LocalWindowInfo.current
        LaunchedEffect(window) { snapshotFlow { window.isWindowFocused }.collect { if (!it) keys.releaseAll() } }
        // At the start, and when the control with the focus is hidden: something must get the keys
        LaunchedEffect(layout.panel, layout.isMenuShown, layout.view) { if (!keys.hasFocus) takeFocus() }

        val isKeyboard = remember { mutableStateOf(false) }
        LidarTheme(if (layout.isDark) DarkColors else LightColors) {
            CompositionLocalProvider(LocalKeyboardFocus provides isKeyboard) {
                Row(
                    Modifier.fillMaxSize()
                        .background(LidarTheme.colors.surface)
                        .trackKeyboardFocus(isKeyboard)
                        .then(keys.receiver)
                        .focusRequester(focus)
                        .focusable(),
                ) {
                    Menu(layout, goal, keys, state, exploredCells?.size, takeFocus)
                    Column(Modifier.weight(1f)) {
                        Header(layout)
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                            Views(layout.view, state, exploredCells.orEmpty(), goal, takeFocus)
                            Toast(message)
                        }
                        Footer(
                            state.position,
                            state.goal,
                            state.plannedPath,
                            state.algorithm,
                            state.movement,
                            viewModel::toggleMoveToGoal,
                        )
                    }
                }
            }
        }
    }

    /** Follows the cells only while they are drawn or counted: nobody collects them for nothing. */
    @Composable
    private fun exploredCells(layout: WindowLayout, areVisible: Boolean): List<Point>? {
        val areDrawn = areVisible && layout.view.hasMap
        val areCounted = layout.isMenuShown && layout.panel == Panel.PATH
        return if (areDrawn || areCounted) viewModel.exploredCells.collectAsState().value else null
    }

    /** The rail and the open panel. */
    @Composable
    private fun Menu(
        layout: WindowLayout,
        goal: GoalInput,
        keys: DrivingKeys,
        state: SimulatorState,
        exploredCells: Int?,
        takeFocus: () -> Unit,
    ) {
        // Keeps what is typed in a panel while another one or none is open
        val panels = rememberSaveableStateHolder()
        if (!layout.isMenuShown) return
        NavigationRail(layout)
        val panel = layout.panel ?: return
        panels.SaveableStateProvider(panel) {
            SidePanel(panel.title, layout::hidePanel) {
                when (panel) {
                    Panel.DRIVE -> DrivePanel(goal, viewModel, keys)
                    Panel.PATH -> PathPanel(state, exploredCells, viewModel)
                    Panel.LIDAR -> LidarPanel(viewModel, keys, takeFocus)
                    Panel.MAP -> MapPanel(state.location, state.isTrajectoryVisible, viewModel)
                }
            }
        }
    }

    @Composable
    private fun Views(
        view: ViewMode,
        state: SimulatorState,
        exploredCells: List<Point>,
        goal: GoalInput,
        takeFocus: () -> Unit,
    ) {
        Row(Modifier.fillMaxSize()) {
            if (view.hasMap) {
                MapSection(state, exploredCells, goal::pick, Modifier.weight(1f).fillMaxHeight())
            }
            if (view.hasSensor) {
                val border = if (view.hasMap) Modifier.edgeLine(Edge.START, LidarTheme.colors.line) else Modifier
                SensorSection(
                    state.view,
                    state.seenArea,
                    state.sensorRays,
                    state.detections,
                    onClick = takeFocus,
                    Modifier.weight(1f).fillMaxHeight().then(border),
                )
            }
        }
    }
}
