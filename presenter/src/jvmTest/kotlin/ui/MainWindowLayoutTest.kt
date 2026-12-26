package ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.toSize
import di.dataModule
import di.domainModule
import di.presenterModule
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.java.KoinJavaComponent.get

private const val WIDTH = 1366
private const val HEIGHT = 700

// Here the height limits the canvases, not the width
private const val WIDE_WIDTH = 1920
private const val LOW_HEIGHT = 600

// What the axes add to the plot of the lidar canvas
private const val AXES_WIDTH = 88
private const val AXES_HEIGHT = 56

@OptIn(InternalComposeUiApi::class)
class MainWindowLayoutTest {
    @Before
    fun setUp() {
        startKoin { modules(dataModule(), domainModule(), presenterModule()) }
    }

    @After
    fun tearDown() = stopKoin()

    private fun showWindow(width: Int, height: Int, check: (List<SemanticsNode>) -> Unit) {
        val scene = ImageComposeScene(width, height, Density(1f)) {
            get<MainWindow>(MainWindow::class.java).start()
        }
        try {
            scene.render().close()
            check(scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = false) })
        } finally {
            scene.close()
        }
    }

    @Test
    fun `panels do not overlap on a laptop screen`() = showWindow(WIDTH, HEIGHT) { nodes ->
        val (lidar, map, parameters) = listOf("lidar", "map", "parameters").map { nodes.boundsOfTag(it) }

        // A canvas squeezed by its column would draw its plot over the neighbour
        assertEquals(1.5f, (lidar.width - AXES_WIDTH) / (lidar.height - AXES_HEIGHT), 0.01f)
        assertFalse("lidar $lidar, map $map", lidar.overlaps(map))
        assertFalse("map $map, parameters $parameters", map.overlaps(parameters))
        listOf(lidar, map, parameters).forEach {
            assertTrue("$it is cut off", it.left >= 0 && it.right <= WIDTH && it.bottom <= HEIGHT)
        }
    }

    @Test
    fun `controls under the canvases are visible in a wide and low window`() =
        showWindow(WIDE_WIDTH, LOW_HEIGHT) { nodes ->
            // The last control under each canvas
            listOf("Set goal by coordinate", "Set fourth sample location").forEach { label ->
                val bottom = nodes.boundsOfButton(label).bottom
                assertTrue("'$label' ends at $bottom", bottom <= LOW_HEIGHT)
            }
        }

    private fun List<SemanticsNode>.boundsOfTag(tag: String) =
        boundsOf { it.config.getOrNull(SemanticsProperties.TestTag) == tag }

    // The button itself, its text is smaller
    private fun List<SemanticsNode>.boundsOfButton(label: String) = boundsOf { node ->
        node.config.getOrNull(SemanticsProperties.Role) == Role.Button && node.children.any { it.hasText(label) }
    }

    private fun SemanticsNode.hasText(text: String) =
        config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == text }

    // The whole size of the node, also the part a parent would cut off
    private fun List<SemanticsNode>.boundsOf(isWanted: (SemanticsNode) -> Boolean): Rect {
        val node = single(isWanted)
        return node.size.toSize().toRect().translate(node.positionInRoot)
    }
}
