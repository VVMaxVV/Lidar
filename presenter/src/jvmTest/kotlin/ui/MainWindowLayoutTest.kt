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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.java.KoinJavaComponent.get

/** A laptop, the smallest window, what is inside its frame on 1366x768 at 150%, and a wide and low window. */
private val SIZES = listOf(1366 to 700, 1024 to 640, 895 to 425, 1920 to 600)
private val PARTS = listOf("rail", "panel", "header", "map", "sensor", "footer")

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
    fun `parts of the window do not overlap and are not cut off`() = SIZES.forEach { (width, height) ->
        showWindow(width, height) { nodes ->
            val parts = PARTS.map { it to nodes.boundsOfTag(it) }
            parts.forEachIndexed { index, (name, bounds) ->
                val isInside = bounds.left >= 0 && bounds.top >= 0 && bounds.right <= width && bounds.bottom <= height
                assertTrue("$width x $height: $name $bounds is cut off", isInside)
                assertTrue("$width x $height: $name $bounds is too small", bounds.width >= 72 && bounds.height >= 60)
                parts.drop(index + 1).forEach { (other, otherBounds) ->
                    val isOverlap = bounds.overlaps(otherBounds)
                    assertFalse("$width x $height: $name $bounds, $other $otherBounds", isOverlap)
                }
            }
            listOf("map", "sensor").forEach {
                assertTrue("$width x $height: $it", nodes.boundsOfTag(it).minDimension >= 250)
            }
        }
    }

    @Test
    fun `all controls are visible without scrolling in the smallest window`() = showWindow(1024, 640) { nodes ->
        val buttons = nodes.filter { it.config.getOrNull(SemanticsProperties.Role) == Role.Button }
        assertTrue("${buttons.size}", buttons.size >= 16)
        buttons.map { it.fullBounds() }.forEach {
            assertTrue("$it", it.left >= 0 && it.top >= 0 && it.right <= 1024 && it.bottom <= 640)
        }
    }

    private fun List<SemanticsNode>.boundsOfTag(tag: String) =
        single { it.config.getOrNull(SemanticsProperties.TestTag) == tag }.fullBounds()

    // The whole size of the node, also the part a parent would cut off
    private fun SemanticsNode.fullBounds(): Rect = size.toSize().toRect().translate(positionInRoot)
}
