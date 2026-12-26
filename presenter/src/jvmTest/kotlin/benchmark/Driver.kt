package benchmark

import model.Position
import model.sealedClass.Movements
import org.koin.java.KoinJavaComponent.get
import viewModel.LidarSettings
import viewModel.Movement
import viewModel.SimulatorViewModel

/** The only part that depends on how the presentation layer is written: the NEW one. */
class Driver(private val app: App) {
    private val viewModel: SimulatorViewModel = get(SimulatorViewModel::class.java)

    fun setup() {
        viewModel.changeLidar { LidarSettings(sectors = 16, fov = 48, visible = 45, measured = 50) }
        app.settle()
        viewModel.setLocation(viewModel.locations[2])
        app.settle()
    }

    /** A short tap on a key. */
    fun move(movement: Movements) {
        viewModel.press(movement)
        viewModel.release(movement)
    }

    fun startAutopilot(x: Int, y: Int) {
        viewModel.setGoal(x.toString(), y.toString())
        viewModel.toggleMoveToGoal()
    }

    fun isAutopilotRunning() = viewModel.state.value.movement == Movement.MOVING

    fun position(): Position? = viewModel.state.value.position
}
