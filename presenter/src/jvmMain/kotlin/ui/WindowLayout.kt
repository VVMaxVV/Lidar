package ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import ui.theme.LidarIcons

/** The panels that the rail opens. */
internal enum class Panel(val title: String, val icon: ImageVector) {
    DRIVE("Drive", LidarIcons.Drive),
    PATH("Path", LidarIcons.Path),
    LIDAR("Lidar", LidarIcons.Lidar),
    MAP("Map", LidarIcons.Map),
}

/** What the middle of the window shows. */
internal enum class ViewMode(val title: String, val hasMap: Boolean, val hasSensor: Boolean) {
    BOTH("Both", true, true),
    MAP("Map", true, false),
    SENSOR("Sensor", false, true),
}

/** Which parts of the window are shown and in which theme. */
@Stable
internal class WindowLayout {
    /** The open panel, it is remembered while the menu is hidden. */
    var panel by mutableStateOf<Panel?>(Panel.DRIVE)
        private set
    var view by mutableStateOf(ViewMode.BOTH)
    var isMenuShown by mutableStateOf(true)
        private set

    var isDark by mutableStateOf(false)
        private set

    fun toggleTheme() {
        isDark = !isDark
    }

    fun togglePanel(pressed: Panel) {
        panel = pressed.takeIf { it != panel }
    }

    fun hidePanel() {
        panel = null
    }

    fun toggleMenu() {
        isMenuShown = !isMenuShown
    }
}
