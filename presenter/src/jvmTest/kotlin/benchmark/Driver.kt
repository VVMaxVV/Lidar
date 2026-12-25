package benchmark

import model.Point
import model.Position
import model.TiltAngle
import model.sealedClass.LocationSample
import model.sealedClass.Movements
import org.koin.java.KoinJavaComponent.get
import viewModel.ControllerMovementsViewModel
import viewModel.LocationViewModel
import viewModel.NavigationViewModel
import viewModel.RayCalculationViewModel
import viewModel.RefreshContentCanvasViewModel

/** The only part that depends on how the presentation layer is written: the OLD one. */
class Driver(private val app: App) {
    private val movements: ControllerMovementsViewModel = get(ControllerMovementsViewModel::class.java)
    private val rays: RayCalculationViewModel = get(RayCalculationViewModel::class.java)
    private val location: LocationViewModel = get(LocationViewModel::class.java)
    private val navigation: NavigationViewModel = get(NavigationViewModel::class.java)
    private val canvas: RefreshContentCanvasViewModel = get(RefreshContentCanvasViewModel::class.java)

    fun setup() {
        rays.setupConfiguration(17, 48, 50, 45)
        canvas.refreshContent()
        app.settle()
        location.setSampleLocation(LocationSample.ThirdSample)
        app.settle()
        navigation.setCurrentPosition(Position(Point(0, 0), TiltAngle(0)))
        canvas.refreshContent()
        app.settle()
    }

    /** What one key press does (the real app runs it twice: on press and on release). */
    fun move(movement: Movements) {
        movements.move(movement)
        rays.fetchPointsInterception()
    }

    fun startAutopilot(x: Int, y: Int) {
        navigation.setGoalCoordinates(Point(x, y))
        movements.buttonControlMovement()
    }

    fun isAutopilotRunning() =
        movements.movementTowardsGoalState.value is ControllerMovementsViewModel.MovementTowardsGoal.Continues

    fun position(): Position? = navigation.currentPosition.value
}
