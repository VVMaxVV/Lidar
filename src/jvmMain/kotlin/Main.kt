import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import di.dataModule
import di.domainModule
import di.presenterModule
import org.koin.core.context.startKoin
import org.koin.java.KoinJavaComponent.get
import ui.MainWindow
import java.awt.GraphicsEnvironment

fun main() {
    uploadModules()
    val sizes = windowSizes(GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds.size)
    application {
        Window(
            onCloseRequest = ::exitApplication,
            // Centered in the usable area: a window as big as that area must start in its corner
            state = rememberWindowState(
                position = WindowPosition(Alignment.Center),
                width = sizes.initial.width.dp,
                height = sizes.initial.height.dp,
            ),
            title = "Lidar",
        ) {
            LaunchedEffect(Unit) { window.minimumSize = sizes.minimum }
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
