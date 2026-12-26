package repository

import exception.GoalTooFarException
import factory.AStarPathFactory
import factory.FakePathFactory
import factory.FullSearchPlannerFactory
import factory.PathFactories
import factory.PathPlanner
import factory.PathPlannerFactory
import factory.PathSearch
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import model.Area
import model.Cell
import model.ExploredCells
import model.PathAlgorithm
import model.Point
import model.Position
import model.Robot
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

internal class PathRepositoryImplTest {
    private val repository =
        PathRepositoryImpl(PathFactories(mapOf(PathAlgorithm.A_STAR to FullSearchPlannerFactory(AStarPathFactory()))))

    private suspend fun getPath(start: Point, goal: Point, isReachable: (Point) -> Boolean = { true }) =
        repository.getPath(Position(start, TiltAngle.ofDegrees(0.0)), goal, isReachable)

    @Test
    fun `GIVEN fractional start more than 1 away from the goal THEN the path has a step to make`() = runBlocking {
        // Cutting off the fraction would put this start into the goal cell
        val path = getPath(Point(-4.17, 0.98), Point(-5, 0))

        assertTrue(path.size >= 2)
        assertEquals(Point(-5.0, 0.0), path.last())
    }

    @Test
    fun `GIVEN points far from the origin THEN the path is found around the wall`() = runBlocking {
        repository.addObstacle((-5..5).map { Point(500, it) })

        val path = getPath(Point(490, 0), Point(510, 0))

        // 20 steps across and 6 around each way
        assertEquals(33, path.size)
        assertEquals(Point(510.0, 0.0), path.last())
    }

    @Test
    fun `GIVEN a search far from the origin THEN its cells are in the world, until it is forgotten`() = runBlocking {
        val wall = (-5..5).map { Point(500, it) }
        repository.addObstacle(wall)

        val path = getPath(Point(490, 0), Point(510, 0))

        val centres = repository.getExploredCells().value!!.centres
        assertTrue(centres.containsAll(path))
        assertTrue(centres.none { it in wall })
        repository.forgetSearch()
        assertNull(repository.getExploredCells().value)
        getPath(Point(490, 0), Point(510, 0))
        repository.clearMemorySpace()
        assertNull(repository.getExploredCells().value)
    }

    @Test
    fun `GIVEN only A star is implemented THEN it is the default and no other one can be set`() {
        assertEquals(setOf(PathAlgorithm.A_STAR), repository.getAlgorithms())
        assertEquals(PathAlgorithm.A_STAR, repository.getAlgorithm())

        assertThrows(IllegalArgumentException::class.java) { repository.setAlgorithm(PathAlgorithm.D_STAR_LITE) }

        assertEquals(PathAlgorithm.A_STAR, repository.getAlgorithm())
    }

    @Test
    fun `GIVEN two algorithms THEN the set one searches, also after the map is cleared`() = runBlocking {
        val fakes = PathAlgorithm.entries.associateWith { FakePathFactory() }
        val repository = PathRepositoryImpl(PathFactories(fakes.mapValues { FullSearchPlannerFactory(it.value) }))
        val start = Position(Point(0, 0), TiltAngle.ofDegrees(0.0))
        fun searches() = fakes.values.map { it.searches }

        repository.getPath(start, Point(5, 0)) { true }
        assertEquals(listOf(1, 0), searches())

        repository.setAlgorithm(PathAlgorithm.D_STAR_LITE)
        repository.getPath(start, Point(5, 0)) { true }
        repository.clearMemorySpace()
        repository.getPath(start, Point(5, 0)) { true }
        assertEquals(listOf(1, 2), searches())
    }

    @Test
    fun `GIVEN another algorithm is set during a search THEN the cells of the old one are not shown`() = runBlocking {
        lateinit var repository: PathRepository
        val old = FakePathFactory { repository.setAlgorithm(PathAlgorithm.D_STAR_LITE) }
        val factories = mapOf(PathAlgorithm.A_STAR to old, PathAlgorithm.D_STAR_LITE to FakePathFactory())
        repository = PathRepositoryImpl(PathFactories(factories.mapValues { FullSearchPlannerFactory(it.value) }))
        val start = Position(Point(0, 0), TiltAngle.ofDegrees(0.0))

        repository.getPath(start, Point(5, 0)) { true }
        assertNull(repository.getExploredCells().value)

        repository.getPath(start, Point(5, 0)) { true }
        assertEquals(listOf(Point(0, 0), Point(5, 0)), repository.getExploredCells().value!!.centres)
    }

    @Test
    fun `GIVEN the algorithm is changed there and back during a search THEN its cells are not shown`() = runBlocking {
        lateinit var repository: PathRepository
        val aStar = FakePathFactory {
            repository.setAlgorithm(PathAlgorithm.D_STAR_LITE)
            repository.setAlgorithm(PathAlgorithm.A_STAR)
        }
        val factories = mapOf(PathAlgorithm.A_STAR to aStar, PathAlgorithm.D_STAR_LITE to FakePathFactory())
        repository = PathRepositoryImpl(PathFactories(factories.mapValues { FullSearchPlannerFactory(it.value) }))

        repository.getPath(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)), Point(5, 0)) { true }

        assertNull(repository.getExploredCells().value)
    }

    @Test
    fun `GIVEN goal too far to search THEN it is told`() {
        listOf(
            Point(2_000_000_000, 2_000_000_000),
            Point(Int.MAX_VALUE, 0),
            Point(Int.MIN_VALUE, 0),
            Point(0, Int.MIN_VALUE),
        ).forEach { goal ->
            assertThrows(GoalTooFarException::class.java) { runBlocking { getPath(Point(0, 0), goal) } }
        }
    }

    @Test
    fun `GIVEN coordinate just below a whole number THEN it belongs to the nearest cell`() = runBlocking {
        val path = getPath(Point(-4e-8, 0.0), Point(2, 0))

        assertEquals(Point(0.0, 0.0), path.first())
        assertEquals(3, path.size)
    }

    @Test
    fun `GIVEN unit steps in turned directions THEN the robot is in the cell of the ideal position`() = runBlocking {
        // Halves are the worst case: the smallest error moves them to another cell
        for (startX in listOf(0.0, 0.5, -0.5)) {
            var point = Point(startX, 0.5)
            var heading = TiltAngle.ofDegrees(0.0)
            val ideal = point
            repeat(20) {
                repeat(4) {
                    repeat(7) { point = point.atDistance(1.0, 90 + heading.degrees) }
                    repeat(18) { heading = heading.rotatedBy(5.0) }
                }
                assertEquals(getPath(ideal, ideal).first(), getPath(point, point).first())
            }
        }
    }

    @Test
    fun `GIVEN gap of one cell THEN widened walls do not close it`() = runBlocking {
        repository.addObstacle((-20..20).filter { it != 3 }.map { Point(5, it) })

        val path = getPath(Point(0, 0), Point(10, 0))

        assertTrue(Point(5, 3) in path)
        assertEquals(17, path.size)
    }

    @Test
    fun `GIVEN goal beside a wall but in its cell THEN the path ends at the goal itself`() = runBlocking {
        val wall = (-20..20).map { Point(5.3, it / 4.0) }
        repository.addObstacle(wall)

        val path = getPath(Point(0, 0), Point(4.7, 2.0))

        // The cells of the wall have x = 5
        assertEquals(listOf(Point(4, 2), Point(4.7, 2.0)), path.takeLast(2))
        // The robot would touch the wall there, or stand in it
        assertTrue(getPath(Point(0, 0), Point(4.95, 2.0)).isEmpty())
        assertTrue(getPath(Point(0, 0), Point(5.3, 2.1)).isEmpty())
    }

    @Test
    fun `GIVEN end of a wall between the goal and the middle of its cell THEN the path comes from another cell`() =
        runBlocking {
            repository.addObstacle((0..85).map { Point(-0.03, 0.51 + it / 10.0) })
            val goal = Point(0.48, 0.45)

            assertEquals(listOf(Point(1, 0), goal), getPath(Point(5, 0), goal).takeLast(2))
        }

    @Test
    fun `GIVEN passage of two units THEN it is passable wherever its walls are`() = runBlocking {
        for (left in listOf(0.0, 0.25, 0.5, 0.75)) {
            repository.clearMemorySpace()
            for (x in listOf(left, left + 2)) repository.addObstacle((-20..20).map { Point(x, it / 4.0) })
            // Around the walls it would be longer than the 21 cells between them
            assertEquals(21, getPath(Point(left + 1, -10.0), Point((left + 1).roundToInt(), 10)).size)
        }
    }

    @Test
    fun `GIVEN occupied start cell THEN the path starts at the nearest free cell that is reachable`() = runBlocking {
        repository.addObstacle((-5..5).map { Point(5, it) })
        val start = Point(5.1, 0.2)

        assertEquals(Point(6, 0), getPath(start, Point(0, 0)).first())
        assertEquals(Point(4, 0), getPath(start, Point(10, 0)) { it.x < 5 }.first())
        assertTrue(getPath(start, Point(10, 0)) { false }.isEmpty())
    }

    /** Every planner that was created and what it got. A search waits for [gate], also after it is cancelled. */
    private class FakePlanners : PathPlannerFactory {
        class Planner(val goal: Cell) {
            val appeared = mutableListOf<List<Cell>>()
        }

        val planners = mutableListOf<Planner>()
        private val searches = Channel<Unit>(Channel.CONFLATED)
        var gate: CompletableDeferred<Unit>? = null
        override val maxCells = 1_000_000L

        /** Until the search has come to the gate. The ones after it do not wait. */
        suspend fun awaitSearch() {
            searches.receive()
            gate = null
        }

        override fun create(goal: Cell): PathPlanner {
            val planner = Planner(goal).also(planners::add)
            return object : PathPlanner {
                override suspend fun plan(
                    start: Cell,
                    heading: TiltAngle,
                    area: Area,
                    appeared: List<Cell>,
                ): PathSearch {
                    planner.appeared += appeared
                    val opened = gate ?: return found(start)
                    searches.send(Unit)
                    withContext(NonCancellable) { opened.await() }
                    return found(start)
                }

                private fun found(start: Cell): PathSearch {
                    val path = listOf(start.centre, goal.centre)
                    return PathSearch(path, ExploredCells { path })
                }
            }
        }
    }

    private val fake = FakePlanners()
    private val fakeRepository = PathRepositoryImpl(PathFactories(PathAlgorithm.entries.associateWith { fake }))

    private suspend fun search(goal: Point = Point(9, 0), start: Point = Point(0, 0)) =
        fakeRepository.getPath(Position(start, TiltAngle.ofDegrees(0.0)), goal) { true }

    private fun appeared() = fake.planners.map { it.appeared }

    /** Does [during] while a search runs, and lets it end. */
    private suspend fun searchWhile(during: suspend () -> Unit) = coroutineScope {
        val gate = CompletableDeferred<Unit>()
        fake.gate = gate
        val search = launch { search() }
        fake.awaitSearch()
        during()
        gate.complete(Unit)
        search.join()
    }

    @Test
    fun `GIVEN searches for one goal THEN the planner is the same and gets only the new cells`() = runBlocking {
        fakeRepository.addObstacle(listOf(Point(5, 5), Point(5, 6)))
        search()
        // The second point is in a cell that is known already
        fakeRepository.addObstacle(listOf(Point(5, 7), Point(5.2, 5.0)))
        search(start = Point(1, 0))
        search(goal = Point(9.1, 0.1))

        assertEquals(listOf(listOf(listOf(Cell(5, 5), Cell(5, 6)), listOf(Cell(5, 7)), emptyList())), appeared())
    }

    @Test
    fun `GIVEN another goal cell THEN another planner gets the whole map`() = runBlocking {
        fakeRepository.addObstacle(listOf(Point(5, 5)))
        search()
        search(goal = Point(9, 9))
        // The end of the path moves to a cell beside
        fakeRepository.addObstacle(listOf(Point(8.6, 8.6)))
        search(goal = Point(9.4, 9.4))

        val wholeMap = listOf(Cell(5, 5), Cell(9, 9))
        assertEquals(listOf(listOf(wholeMap.take(1)), listOf(wholeMap.take(1)), listOf(wholeMap)), appeared())
        assertTrue(fake.planners.last().goal != Cell(9, 9))
    }

    @Test
    fun `GIVEN the search is forgotten, the map cleared or the algorithm changed THEN the planner is not used again`() =
        runBlocking {
            fakeRepository.addObstacle(listOf(Point(5, 5)))
            search()
            fakeRepository.forgetSearch()
            search()
            fakeRepository.setAlgorithm(PathAlgorithm.D_STAR_LITE)
            fakeRepository.setAlgorithm(PathAlgorithm.A_STAR)
            search()
            fakeRepository.clearMemorySpace()
            fakeRepository.addObstacle(listOf(Point(6, 6)))
            search()

            val old = listOf(listOf(Cell(5, 5)))
            assertEquals(listOf(old, old, old, listOf(listOf(Cell(6, 6)))), appeared())
        }

    @Test
    fun `GIVEN an obstacle seen during a search THEN the next search gets it`() = runBlocking {
        searchWhile { fakeRepository.addObstacle(listOf(Point(5, 5))) }
        search()

        assertEquals(listOf(listOf(emptyList(), listOf(Cell(5, 5)))), appeared())
    }

    @Test
    fun `GIVEN something makes a running search out of date THEN neither its planner nor its cells are kept`() =
        runBlocking {
            val changes = listOf<suspend () -> Unit>(
                { fakeRepository.forgetSearch() },
                { fakeRepository.clearMemorySpace() },
                { fakeRepository.setAlgorithm(PathAlgorithm.D_STAR_LITE) },
            )
            changes.forEach { change ->
                val before = fake.planners.size
                searchWhile(change)
                assertNull(fakeRepository.getExploredCells().value)

                search()

                assertEquals(before + 2, fake.planners.size)
                fakeRepository.forgetSearch()
            }
        }

    @Test
    fun `GIVEN a cancelled search still runs THEN the next one has its own planner and keeps it`() = runBlocking {
        fakeRepository.addObstacle(listOf(Point(5, 5)))
        search()
        val gate = CompletableDeferred<Unit>()
        fake.gate = gate
        val old = launch { search() }
        fake.awaitSearch()
        old.cancel()

        search()
        val explored = fakeRepository.getExploredCells().value
        gate.complete(Unit)
        old.join()
        search()

        assertTrue(old.isCancelled)
        assertSame(fake.planners[1], fake.planners.last())
        val wholeMap = listOf(Cell(5, 5))
        assertEquals(listOf(listOf(wholeMap, emptyList()), listOf(wholeMap, emptyList())), appeared())
        assertTrue(explored != null && fakeRepository.getExploredCells().value != null)
    }

    @Test
    fun `GIVEN clearance of half a cell THEN the robot fits into it`() {
        assertTrue(Robot.RADIUS < 0.5)
    }
}
