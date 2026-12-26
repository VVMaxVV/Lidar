package ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import model.LidarConfiguration
import model.Line
import model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import ui.theme.LidarTheme

/** From half of the smallest window to the whole big one. */
private val SIZES = listOf(Size(271f, 260f), Size(336f, 507f), Size(504f, 667f), Size(1008f, 667f), Size(1900f, 900f))

/** The scales of the map and of the sensor with real texts. */
internal class ScalesTest {
    @get:Rule
    val rule = createComposeRule()

    private val density = Density(1f)
    private lateinit var measure: (String) -> TextLayoutResult

    @Before
    fun setUp() = rule.setContent {
        val measurer = rememberTextMeasurer()
        measure = { measurer.measure(it, LidarTheme.small) }
    }

    private fun assertReadable(labels: List<MapLabel>, canvas: Size, case: String) {
        labels.forEachIndexed { index, label ->
            val bounds = label.bounds
            assertEquals("$case: $bounds is cut off", bounds, bounds.intersect(canvas.toRect()))
            labels.drop(index + 1).forEach { assertFalse("$case: $bounds, ${it.bounds}", bounds.overlaps(it.bounds)) }
        }
    }

    @Test
    fun `GIVEN any size of the location THEN all walls and separate labels are on the map`() {
        for (size in SIZES) {
            for (halfSize in listOf(3, 10, 20, 47, 90, 400)) {
                val walls = room(halfSize).walls
                val case = "$halfSize in $size"

                val scale = MapScales(walls, density, measure).at(size)

                assertReadable(scale.labels, size, case)
                assertTrue(case, scale.labels.map { it.text.layoutInput.text.text }.contains("0"))
                val inner = Rect(Offset.Zero, size).deflate(47f)
                walls.forEach { assertTrue(case, inner.contains(scale.viewport.toScreen(it.startPoint))) }
            }
        }
    }

    @Test
    fun `GIVEN a room away from zero THEN both its axes have numbers and the grid is not empty`() {
        for (size in SIZES) {
            for (range in listOf(1..9, 12..18, -18..-12, 103..108)) {
                val walls = room(range).walls

                val scale = MapScales(walls, density, measure).at(size)

                assertReadable(scale.labels, size, "$range in $size")
                // Under the walls and to the left of them
                val corner = scale.viewport.toScreen(Point(range.first, range.first))
                val (alongX, alongY) = scale.labels.partition { it.topLeft.y > corner.y }
                listOf(alongX, alongY).forEach { labels ->
                    val inside = labels.count { it.text.layoutInput.text.text.toInt() in range }
                    assertTrue("$range in $size: $inside", inside >= 2)
                }
            }
        }
    }

    @Test
    fun `GIVEN the first location THEN the numbers are tens as in the design`() {
        val walls = listOf(Line(Point(-10, -10), Point(-10, 20)), Line(Point(10, 20), Point(10, -10)))

        val labels = MapScales(walls, density, measure).at(SIZES[2]).labels

        assertEquals(setOf("-10", "0", "10", "20"), labels.map { it.text.layoutInput.text.text }.toSet())
    }

    @Test
    fun `GIVEN the same size THEN the map scale is not calculated again`() {
        val scales = MapScales(room(10).walls, density, measure)

        assertTrue(scales.at(SIZES[0]) === scales.at(SIZES[0]))
        assertFalse(scales.at(SIZES[0]) === scales.at(SIZES[1]))
    }

    @Test
    fun `GIVEN one wall or none THEN there is still a map`() {
        listOf(emptyList(), listOf(Line(Point(5, 0), Point(5, 30)))).forEach { walls ->
            val viewport = MapScales(walls, density, measure).at(SIZES[2]).viewport
            assertTrue("$viewport", viewport.scale > 0 && viewport.scale.isFinite())
        }
    }

    @Test
    fun `GIVEN any field of view THEN it and its labels are inside`() {
        for (size in SIZES) {
            for (fov in 16..160 step 16) {
                for (range in listOf(1.0, 45.0, 150.0)) {
                    val case = "$fov degrees, $range m in $size"
                    val view = LidarConfiguration(16, fov.toDouble(), range)

                    val scale = getSensorScale(view, size, density, measure)

                    assertReadable(scale.labels, size, case)
                    assertEquals(case, "${range.toInt()} m", scale.labels.first().text.layoutInput.text.text)
                    val radius = scale.radii.last()
                    assertTrue(case, radius > 50)
                    assertEquals(case, radius, scale.viewport.scale * range.toFloat(), 0.01f)
                    // Under the caption
                    assertTrue(case, scale.viewport.origin.y - radius >= 48)
                }
            }
        }
    }

    @Test
    fun `GIVEN a short range THEN its labels differ`() {
        val labels = getSensorScale(LidarConfiguration(16, 48.0, 1.0), SIZES[2], density, measure).labels

        assertEquals(listOf("1 m", "0.7 m", "0.3 m"), labels.map { it.text.layoutInput.text.text })
    }
}
