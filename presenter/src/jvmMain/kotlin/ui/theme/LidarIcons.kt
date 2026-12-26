package ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The outline icons of the design. An icon takes the color of its tint. */
internal object LidarIcons {
    val Drive = icon("Drive", 20, "M10 2.5 16 17l-6-3.2L4 17z", StrokeCap.Butt)
    val Path = icon(
        "Path",
        20,
        "M2.5 15.5a2 2 0 1 0 4 0a2 2 0 1 0-4 0M13.5 4.5a2 2 0 1 0 4 0a2 2 0 1 0-4 0M6.5 15.5H10v-11h3.5",
    )
    val Lidar = icon(
        "Lidar",
        20,
        "M10 17 3 6.5M10 17l7-10.5M3 6.5a12.6 12.6 0 0 1 14 0M6.6 11.8a6.2 6.2 0 0 1 6.8 0",
    )
    val Map = icon("Map", 20, "M3 3h14v14H3zM3 10h6M13 10h4M10 14v3")
    val HidePanel = icon("HidePanel", 18, "M10 4.5 5.5 9l4.5 4.5M14 4.5 9.5 9l4.5 4.5")
    val Menu = icon("Menu", 18, "M2.5 3.5h13v11h-13zM7 3.5v11", StrokeCap.Butt)

    /** A circle with its right half filled. */
    val Theme = icon(
        "Theme",
        20,
        "M10 3a7 7 0 1 0 0 14a7 7 0 1 0 0-14z",
        StrokeCap.Butt,
        filledPath = "M10 3a7 7 0 0 1 0 14z",
    )

    private fun icon(
        name: String,
        size: Int,
        path: String,
        cap: StrokeCap = StrokeCap.Round,
        filledPath: String = "",
    ) = ImageVector.Builder(name, size.dp, size.dp, size.toFloat(), size.toFloat())
        .addPath(addPathNodes(filledPath), fill = SolidColor(Color.Black))
        .addPath(
            pathData = addPathNodes(path),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineCap = cap,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
}
