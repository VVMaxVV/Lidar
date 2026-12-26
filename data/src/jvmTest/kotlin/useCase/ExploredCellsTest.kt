package useCase

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import model.PathAlgorithm
import model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

internal class ExploredCellsTest {
    private val simulator = Simulator()
    private val explored = simulator.koin.get<GetExploredCellsUseCase>().execute()

    @Test
    fun `GIVEN a drive THEN the cells of its last search are known until it is cancelled`() = simulator.run {
        simulator.start(3, Point(0, 0))
        assertNull(explored.value)
        simulator.setGoal(Point(80, 15))
        val drive = launch { simulator.koin.get<MoveToGoalUseCase>().execute() }
        delay(1.seconds)
        val first = explored.value
        val searches = simulator.searches

        delay(5.seconds)

        val last = explored.value
        assertTrue(simulator.searches > searches)
        assertTrue(first != null && last != null && first !== last)
        // The path goes over whole cells that the search has looked at
        val centres = last!!.centres
        assertTrue(simulator.plannedPath.isNotEmpty() && centres.containsAll(simulator.plannedPath))
        assertEquals(centres.size, centres.toSet().size)
        drive.cancel()
        drive.join()
        assertNull(explored.value)
    }

    @Test
    fun `GIVEN a drive with D star Lite THEN its searches look only at what is new, and that can be nothing`() {
        val simulator = Simulator(PathAlgorithm.D_STAR_LITE)
        simulator.run {
            simulator.start(FOURTH, Point(0, 0))
            val cells = simulator.koin.get<GetExploredCellsUseCase>().execute()
            val looked = mutableListOf<Int>()
            val follower = launch { cells.filterNotNull().collect { looked += it.centres.size } }

            simulator.drive(Point(80, 15))

            follower.cancel()
            assertEquals(simulator.searches, looked.size)
            assertTrue("$looked", looked.first() > 0 && looked.drop(1).any { it > 0 } && 0 in looked)
            assertNull(cells.value)
        }
    }

    @Test
    fun `GIVEN a finished drive THEN its cells are gone`() = simulator.run {
        simulator.start(0, Point(0, 0))
        simulator.setGoal(Point(0, 5))
        val drive = launch { simulator.koin.get<MoveToGoalUseCase>().execute() }
        delay(0.2.seconds)
        assertNotNull(explored.value)

        drive.join()

        assertEquals(Point(0, 5), simulator.point)
        assertNull(explored.value)
    }
}
