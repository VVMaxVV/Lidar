package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ui.theme.LidarTheme

private val COLOR = Color.Red

internal class PixelsTest {
    private fun pixelsOf(content: @Composable () -> Unit): Pixels {
        val scene = ImageComposeScene(400, 200, Density(1f)) { content() }
        try {
            return Pixels(scene.render().use { it.toComposeImageBitmap() })
        } finally {
            scene.close()
        }
    }

    @Test
    fun `the smooth edge of a letter is not taken for a spot or a line`() {
        val pixels = pixelsOf {
            Column {
                listOf(LidarTheme.body, LidarTheme.strong, LidarTheme.title, LidarTheme.small).forEach {
                    Text("Drive Lidar Map Hide menu Goal 80, 15 ← W →", color = COLOR, style = it)
                }
            }
        }

        assertTrue(pixels.hasText(COLOR))
        // A thick letter can have a spot of its own color, but not of the colors between it and the background
        val edges = pixels.all.distinct() - COLOR - pixels.all.last()
        assertTrue(edges.isNotEmpty())
        edges.forEach {
            assertFalse("A spot of ${it.hex}", pixels.hasSpot(it))
            assertFalse("A line of ${it.hex}", pixels.hasLine(it))
        }
    }

    @Test
    fun `a spot and thin lines both ways are found`() {
        fun of(width: Int, height: Int) = pixelsOf {
            Box(Modifier.size(width.dp, height.dp).edgeLine(Edge.TOP, COLOR).edgeLine(Edge.START, COLOR))
        }

        assertTrue(of(60, 5).hasLine(COLOR))
        assertTrue(of(5, 60).hasLine(COLOR))
        assertFalse(of(60, 5).hasSpot(COLOR))
        assertTrue(pixelsOf { Box(Modifier.size(3.dp).background(COLOR)) }.hasSpot(COLOR))
    }
}
