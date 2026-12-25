import org.junit.Assert.assertEquals
import org.junit.Test
import java.awt.Dimension

internal class WindowSizesTest {
    private fun assertSizes(usable: Dimension, initial: Dimension, minimum: Dimension) =
        assertEquals("$usable", WindowSizes(initial, minimum), windowSizes(usable))

    @Test
    fun `GIVEN a big screen THEN the normal sizes are used`() {
        // 1920x1080 without scaling
        assertSizes(Dimension(1920, 1032), initial = Dimension(1280, 720), minimum = Dimension(1024, 640))
    }

    @Test
    fun `GIVEN a scaled screen lower than the window THEN the window is as high as its usable area`() {
        // 1920x1080 at 150%
        assertSizes(Dimension(1280, 672), initial = Dimension(1280, 672), minimum = Dimension(1024, 640))
        // 1366x768 at 125%
        assertSizes(Dimension(1093, 566), initial = Dimension(1093, 566), minimum = Dimension(1024, 566))
        // 1920x1080 at 175%
        assertSizes(Dimension(1097, 569), initial = Dimension(1097, 569), minimum = Dimension(1024, 569))
    }

    @Test
    fun `GIVEN a screen smaller than the minimum THEN the window fills its usable area`() {
        // 1920x1080 at 200%
        assertSizes(Dimension(960, 516), initial = Dimension(960, 516), minimum = Dimension(960, 516))
        // 1366x768 at 150%
        assertSizes(Dimension(911, 464), initial = Dimension(911, 464), minimum = Dimension(911, 464))
    }
}
