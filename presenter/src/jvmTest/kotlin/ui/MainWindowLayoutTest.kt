package ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.toRect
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

    @Test
    fun `panels do not overlap on a laptop screen`() {
        val scene = ImageComposeScene(WIDTH, HEIGHT, Density(1f)) {
            get<MainWindow>(MainWindow::class.java).start()
        }
        try {
            scene.render().close()
            val nodes = scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = false) }
            val (lidar, map, parameters) = listOf("lidar", "map", "parameters").map { nodes.boundsOf(it) }

            // A canvas squeezed by its column would draw its plot over the neighbour
            assertEquals(1.5f, (lidar.width - AXES_WIDTH) / (lidar.height - AXES_HEIGHT), 0.01f)
            assertFalse("lidar $lidar, map $map", lidar.overlaps(map))
            assertFalse("map $map, parameters $parameters", map.overlaps(parameters))
            listOf(lidar, map, parameters).forEach {
                assertTrue("$it is cut off", it.left >= 0 && it.right <= WIDTH && it.bottom <= HEIGHT)
            }
        } finally {
            scene.close()
        }
    }

    // The whole size of the node, also the part a parent would cut off
    private fun List<SemanticsNode>.boundsOf(tag: String): Rect {
        val node = single { it.config.getOrNull(SemanticsProperties.TestTag) == tag }
        return node.size.toSize().toRect().translate(node.positionInRoot)
    }
}
