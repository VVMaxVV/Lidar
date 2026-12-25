import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import di.dataModule
import di.domainModule
import di.presenterModule
import org.koin.core.context.startKoin
import org.koin.java.KoinJavaComponent.get
import ui.MainWindow
import java.awt.Dimension

private const val WINDOW_WIDTH = 1280
private const val WINDOW_HEIGHT = 720
private const val MIN_WINDOW_WIDTH = 1024
private const val MIN_WINDOW_HEIGHT = 640

fun main() {
    uploadModules()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(width = WINDOW_WIDTH.dp, height = WINDOW_HEIGHT.dp),
            title = "Lidar",
        ) {
            LaunchedEffect(Unit) { window.minimumSize = Dimension(MIN_WINDOW_WIDTH, MIN_WINDOW_HEIGHT) }
            (get(MainWindow::class.java) as MainWindow).start()
        }
    }
}

private fun uploadModules() {
    startKoin {
        modules(
            dataModule(),
            domainModule(),
            presenterModule(),
        )
    }
}
