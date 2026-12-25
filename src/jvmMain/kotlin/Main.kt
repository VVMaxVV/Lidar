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

private const val WINDOW_WIDTH = 1920
private const val WINDOW_HEIGHT = 700

fun main() {
    uploadModules()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(width = WINDOW_WIDTH.dp, height = WINDOW_HEIGHT.dp),
            title = "Lidar",
        ) {
            (get(MainWindow::class.java) as MainWindow).start()
        }
    }
}

private fun uploadModules() {
    startKoin {
        modules(
            dataModule,
            domainModule,
            presenterModule,
        )
    }
}
