import java.awt.Dimension
import kotlin.math.min

private const val WIDTH = 1280
private const val HEIGHT = 720
private const val MIN_WIDTH = 1024
private const val MIN_HEIGHT = 640

internal data class WindowSizes(val initial: Dimension, val minimum: Dimension)

/**
 * The sizes of the window on a screen with the [usable] area, which is the screen without the
 * taskbar. Neither size is bigger than that area, so on a small screen the window can be smaller
 * than its normal minimum.
 *
 * All sizes are in AWT user space units. The scaling of the screen is already taken out of them,
 * so they are the same as the dp of a Compose window.
 */
internal fun windowSizes(usable: Dimension) = WindowSizes(
    initial = Dimension(min(WIDTH, usable.width), min(HEIGHT, usable.height)),
    minimum = Dimension(min(MIN_WIDTH, usable.width), min(MIN_HEIGHT, usable.height)),
)
