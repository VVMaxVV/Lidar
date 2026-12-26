package useCase

import factory.AStarPathFactory
import factory.FakePathFactory
import factory.FullSearchPlannerFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import model.PathAlgorithm
import model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import repository.PathRepository
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** The choice of the algorithm with the real repositories and a fake second algorithm. */
internal class PathAlgorithmTest {
    private val other = FakePathFactory()
    private val simulator =
        Simulator(
            factories = mapOf(
                PathAlgorithm.A_STAR to FullSearchPlannerFactory(AStarPathFactory()),
                PathAlgorithm.D_STAR_LITE to FullSearchPlannerFactory(other),
            ),
        )
    private val explored = simulator.koin.get<GetExploredCellsUseCase>().execute()

    private fun select(algorithm: PathAlgorithm) = simulator.koin.get<SetPathAlgorithmUseCase>().execute(algorithm)

    @Test
    fun `GIVEN only the real modules THEN every algorithm can be selected, A star is the first`() {
        val koin = Simulator().koin

        assertEquals(PathAlgorithm.entries.toSet(), koin.get<GetPathAlgorithmsUseCase>().execute())
        assertEquals(PathAlgorithm.A_STAR, koin.get<PathRepository>().getAlgorithm())
    }

    @Test
    fun `GIVEN a drive WHEN another algorithm is selected THEN the robot plans with it and drives on`() =
        simulator.run {
            simulator.start(FOURTH, Point(0, 0))
            val drive = launch { simulator.drive(Point(80, 15)) }
            delay(1.seconds)
            assertEquals(0, other.searches)
            assertTrue(simulator.plannedPath.isNotEmpty())

            select(PathAlgorithm.D_STAR_LITE)

            // Nothing of A* is left, even before the next step of the robot
            assertTrue(simulator.plannedPath.isEmpty())
            assertNull(explored.value)
            val before = simulator.steps.size
            delay(100.milliseconds)
            assertTrue(other.searches > 0)
            assertTrue(simulator.plannedPath.isNotEmpty())
            assertEquals(2, explored.value!!.centres.size)
            val steps = simulator.steps.drop(before)
            assertTrue(steps.size >= 5)
            steps.forEach { assertTrue("${it.way}", it.distance > 0 || it.turn > 0) }
            drive.join()
            assertEquals(Point(80, 15), simulator.point)
            simulator.checkSteps()
        }

    @Test
    fun `GIVEN a drive WHEN the algorithm is changed there and back within a step THEN the cells come back too`() =
        simulator.run {
            simulator.start(FOURTH, Point(0, 0))
            val drive = launch { simulator.drive(Point(80, 15)) }
            delay(1.seconds)
            val searches = simulator.searches

            select(PathAlgorithm.D_STAR_LITE)
            select(PathAlgorithm.A_STAR)
            assertNull(explored.value)
            delay(20.milliseconds)

            assertEquals(searches + 1, simulator.searches)
            assertTrue(simulator.plannedPath.isNotEmpty())
            assertTrue(explored.value!!.centres.isNotEmpty())
            drive.cancel()
        }

    @Test
    fun `GIVEN a drive WHEN its own algorithm is selected again THEN the path stays`() = simulator.run {
        simulator.start(FOURTH, Point(0, 0))
        val drive = launch { simulator.drive(Point(80, 15)) }
        delay(1.seconds)
        val path = simulator.plannedPath
        val cells = explored.value

        select(PathAlgorithm.A_STAR)

        assertTrue(path.isNotEmpty())
        assertEquals(path, simulator.plannedPath)
        assertEquals(cells, explored.value)
        drive.cancel()
    }

    @Test
    fun `GIVEN a selected algorithm THEN it survives a new goal, a stop and another location`() = simulator.run {
        select(PathAlgorithm.D_STAR_LITE)
        simulator.start(FIRST, Point(0, 0))
        simulator.setGoal(Point(0, 5))
        val drive = launch { simulator.koin.get<MoveToGoalUseCase>().execute() }
        delay(200.milliseconds)
        drive.cancel()
        drive.join()
        simulator.start(SECOND, Point(0, 0))
        val searches = other.searches

        simulator.drive(Point(0, 1))

        assertEquals(PathAlgorithm.D_STAR_LITE, simulator.koin.get<PathRepository>().getAlgorithm())
        assertTrue(other.searches > searches)
    }
}
