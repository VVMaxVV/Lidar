package ui

import androidx.compose.desktop.ui.tooling.preview.Preview
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.onClick
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.constraintlayout.compose.ConstrainedLayoutReference
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.ConstraintLayoutScope
import androidx.constraintlayout.compose.Dimension
import model.Position
import model.sealedClass.Movements
import util.Viewport
import util.consts.DefaultValues
import util.div
import util.getX
import util.measureViewHeight
import util.measureViewWidth
import util.times
import viewModel.ControllerMovementsViewModel
import viewModel.NavigationViewModel
import viewModel.RayCalculationViewModel
import viewModel.RefreshContentCanvasViewModel

private const val CANVAS_VERTICAL_PADDING = 12f
private const val CANVAS_HORIZONTAL_PADDING = 12f
private const val CANVAS_TOP_MARGIN = 16
private const val CANVAS_START_MARGIN = 64
private const val RULER_FONT_SIZE = 16
private const val ERROR_MESSAGE_MARGIN = 4
private val canvasSize = Size(600f, 400f)

internal class CanvasLidarFragment(
    private val rayCalculationViewModel: RayCalculationViewModel,
    private val controllerMovementsViewModel: ControllerMovementsViewModel,
    private val refreshContentCanvasViewModel: RefreshContentCanvasViewModel,
    private val navigationViewModel: NavigationViewModel
) {
    private var canvasViewSizeState by mutableStateOf<Size?>(null)

    private var rayConfiguration by mutableStateOf(rayCalculationViewModel.rayTracingConfiguration)
    private var apparentVisibility by mutableStateOf(rayCalculationViewModel.apparentVisibility)

    private var currentPosition = mutableStateOf<Position?>(DefaultValues.startPosition)

    private lateinit var canvasReference: ConstrainedLayoutReference
    private lateinit var verticalCanvasRulerReference: ConstrainedLayoutReference
    private lateinit var horizontalCanvasRulerReference: ConstrainedLayoutReference
    private lateinit var errorMessageReference: ConstrainedLayoutReference
    private lateinit var controlButtonsReference: ConstrainedLayoutReference
    private lateinit var currentPositionViewReference: ConstrainedLayoutReference

    @Preview
    @Composable
    fun display() {
        Column {
            ConstraintLayout {
                initConstraintRefs()
                printCanvas()
                printVerticalCanvasRulerLabel()
                printHorizontalCanvasRulerLabel()
                handleErrorMessage()
            }
        }
    }

    private fun ConstraintLayoutScope.initConstraintRefs() {
        canvasReference = createRef()
        verticalCanvasRulerReference = createRef()
        horizontalCanvasRulerReference = createRef()
        errorMessageReference = createRef()
        controlButtonsReference = createRef()
        currentPositionViewReference = createRef()
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun ConstraintLayoutScope.printCanvas() {
        val requester = remember { FocusRequester() }
        LaunchedEffect(Unit) { requester.requestFocus() }
        refreshContentCanvasViewModel.addFocus(requester)
        Canvas(
            Modifier.constrainAs(canvasReference) {
                top.linkTo(parent.top, margin = CANVAS_TOP_MARGIN.dp)
                start.linkTo(parent.start, margin = CANVAS_START_MARGIN.dp)
            }.size(canvasSize.width.dp, canvasSize.height.dp).background(Color.Black)
                .padding(vertical = CANVAS_VERTICAL_PADDING.dp, horizontal = CANVAS_HORIZONTAL_PADDING.dp)
                .onKeyEvent {
                    if (handleKeyEvent(it)) {
                        refreshContentCanvasViewModel.refreshContent(requester)
                        return@onKeyEvent true
                    }
                    return@onKeyEvent false
                }
                .focusRequester(requester)
                .focusable()
                .onClick { requester.requestFocus() }
                .onFocusEvent { rayCalculationViewModel.fetchPointsInterception() }
                .onSizeChanged { canvasViewSizeState = it.toSize() }
        ) {
            setupConfigurationViewModels()
            drawHorizontalRulerLines()
            drawVerticalRulerLines()
            sensorViewport()?.let {
                clipRect {
                    printRays(it)
                    printIntersectionsPoints(it)
                }
            }
        }
    }

    private fun DrawScope.sensorViewport(): Viewport? {
        val depth = apparentVisibility.value?.toFloat() ?: return null
        val horizontalFov = rayConfiguration.value?.horizontalFov ?: return null
        if (depth <= 0f) return null
        return Viewport.sensor(size, halfWidth = getX(depth, 90 - horizontalFov / 2).toFloat(), depth = depth)
    }

    private fun DrawScope.drawHorizontalRulerLines() {
        if (apparentVisibility.value == null) return
        val top = size.height + CANVAS_VERTICAL_PADDING.dp.toPx()
        val bottom = size.height + CANVAS_VERTICAL_PADDING.dp.toPx() * 2
        repeat(DefaultValues.NUM_HORIZONTAL_SCALE_LINES) { i ->
            val x = size.width * i / (DefaultValues.NUM_HORIZONTAL_SCALE_LINES - 1)
            drawLine(Color.Black, Offset(x, top), Offset(x, bottom))
        }
    }

    private fun DrawScope.drawVerticalRulerLines() {
        if (apparentVisibility.value == null) return
        val start = -CANVAS_HORIZONTAL_PADDING.dp.toPx() * 2
        val end = -CANVAS_HORIZONTAL_PADDING.dp.toPx()
        repeat(DefaultValues.NUM_VERTICAL_SCALE_LINES) { i ->
            val y = size.height * i / (DefaultValues.NUM_VERTICAL_SCALE_LINES - 1)
            drawLine(Color.Black, Offset(start, y), Offset(end, y))
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    private fun handleKeyEvent(keyEvent: KeyEvent): Boolean {
        when (keyEvent.key) {
            Key.A -> {
                controllerMovementsViewModel.move(Movements.MoveLeft)
            }

            Key.D -> {
                controllerMovementsViewModel.move(Movements.MoveRight)
            }

            Key.W -> {
                controllerMovementsViewModel.move(Movements.MoveForward)
            }

            Key.S -> {
                controllerMovementsViewModel.move(Movements.MoveBackward)
            }

            Key.DirectionRight -> {
                controllerMovementsViewModel.move(Movements.RotateClockwise)
            }

            Key.DirectionLeft -> {
                controllerMovementsViewModel.move(Movements.RotateCounterclockwise)
            }

            else -> {
                return false
            }
        }
        rayCalculationViewModel.fetchPointsInterception()
        return true
    }

    private fun DrawScope.printRays(viewport: Viewport) {
        rayCalculationViewModel.getUiRays()
        rayCalculationViewModel.rayList.value.map {
            drawLine(
                start = viewport.toScreen(it.start),
                end = viewport.toScreen(it.end),
                color = DefaultValues.raysColor
            )
        }
    }

    private fun DrawScope.printIntersectionsPoints(viewport: Viewport) {
        rayCalculationViewModel.pointList.value.forEach {
            drawLine(
                start = viewport.toScreen(it.first),
                end = viewport.toScreen(it.second),
                strokeWidth = DefaultValues.COLLISION_POINTS_SIZE.dp.toPx(),
                color = DefaultValues.collisionPointsColor
            )
        }
    }

    private fun setupConfigurationViewModels() {
        currentPosition.value?.let {
            navigationViewModel.setCurrentPosition(it)
        }
    }

    @Composable
    private fun ConstraintLayoutScope.printVerticalCanvasRulerLabel() {
        apparentVisibility.value?.let { apparentVisibility ->
            canvasViewSizeState?.let { size ->
                Box(
                    Modifier.constrainAs(verticalCanvasRulerReference) {
                        top.linkTo(canvasReference.top, margin = CANVAS_VERTICAL_PADDING.dp)
                        end.linkTo(canvasReference.start, margin = CANVAS_HORIZONTAL_PADDING.dp)
                        bottom.linkTo(canvasReference.bottom, margin = CANVAS_VERTICAL_PADDING.dp)
                        width = Dimension.wrapContent
                        height = Dimension.fillToConstraints
                    }
                ) {
                    repeat(DefaultValues.NUM_VERTICAL_SCALE_LINES) { i ->
                        measureViewHeight(viewToMeasure = {
                            Text(
                                text = "${(apparentVisibility / (DefaultValues.NUM_VERTICAL_SCALE_LINES - 1f) * (DefaultValues.NUM_VERTICAL_SCALE_LINES - i - 1)).toInt()}m",
                                fontSize = RULER_FONT_SIZE.sp
                            )
                        }) {
                            Text(
                                text = "${(apparentVisibility / (DefaultValues.NUM_VERTICAL_SCALE_LINES - 1f) * (DefaultValues.NUM_VERTICAL_SCALE_LINES - i - 1)).toInt()}m",
                                modifier = Modifier.offset(
                                    0.dp,
                                    (size.height / (DefaultValues.NUM_VERTICAL_SCALE_LINES - 1) * i - it.value / 2).dp
                                ),
                                fontSize = RULER_FONT_SIZE.sp
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ConstraintLayoutScope.printHorizontalCanvasRulerLabel() {
        apparentVisibility.value?.let { apparentVisibility ->
            canvasViewSizeState?.let { size ->
                rayConfiguration.value?.horizontalFov?.let { horizontalFov ->
                    Box(
                        Modifier.constrainAs(horizontalCanvasRulerReference) {
                            top.linkTo(canvasReference.bottom, margin = CANVAS_VERTICAL_PADDING.dp)
                            start.linkTo(canvasReference.start, margin = CANVAS_HORIZONTAL_PADDING.dp)
                            end.linkTo(canvasReference.end, margin = CANVAS_HORIZONTAL_PADDING.dp)
                            width = Dimension.fillToConstraints
                            height = Dimension.wrapContent
                        }
                    ) {
                        val halfSectorWidth = getX(apparentVisibility, 90 - horizontalFov / 2)
                        repeat(DefaultValues.NUM_HORIZONTAL_SCALE_LINES) { i ->
                            measureViewWidth(viewToMeasure = {
                                Text(
                                    text = "${((-halfSectorWidth) + (2 * halfSectorWidth / (DefaultValues.NUM_HORIZONTAL_SCALE_LINES - 1) * i)).toInt()}m",
                                    fontSize = RULER_FONT_SIZE.sp
                                )
                            }) { measuredWidth ->
                                Text(
                                    text = "${((-halfSectorWidth) + (2 * halfSectorWidth / (DefaultValues.NUM_HORIZONTAL_SCALE_LINES - 1) * i)).toInt()}m",
                                    modifier = Modifier.offset(
                                        (size.width / (DefaultValues.NUM_HORIZONTAL_SCALE_LINES - 1) * i - measuredWidth.value / 2).dp,
                                        0.dp
                                    ),
                                    fontSize = RULER_FONT_SIZE.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ConstraintLayoutScope.handleErrorMessage() {
        rayCalculationViewModel.errorText.value?.let {
            Text(
                text = it,
                modifier = Modifier.constrainAs(errorMessageReference) {
                    top.linkTo(canvasReference.top, margin = ERROR_MESSAGE_MARGIN.dp)
                    end.linkTo(canvasReference.end, margin = ERROR_MESSAGE_MARGIN.dp)
                    bottom.linkTo(canvasReference.bottom, margin = ERROR_MESSAGE_MARGIN.dp)
                    start.linkTo(canvasReference.start, margin = ERROR_MESSAGE_MARGIN.dp)
                },
                color = Color.Red
            )
        }
    }
}
