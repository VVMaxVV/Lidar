package factory

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import model.Area
import model.Cell
import model.Point
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

internal class DStarLitePlannerTest {
    /** A map that grows, with both algorithms that look for paths over it to one goal. */
    private inner class World(val goal: Cell, maxCells: Long = 1L shl 20) {
        val planner = DStarLitePlanner(goal, maxCells)
        private val aStar = FullSearchPlanner(goal, AStarPathFactory())
        val obstacles = linkedSetOf<Cell>()
        private var seen = 0

        /** The same area as in the repository: everything known and a free border. */
        fun area(start: Cell): Area {
            val cells = obstacles + start + goal
            val minX = cells.minOf { it.x } - 1
            val minY = cells.minOf { it.y } - 1
            return Area(minX, minY, cells.maxOf { it.x } - minX + 2, cells.maxOf { it.y } - minY + 2)
        }

        /** Plans with both, checks everything about the result and returns it. */
        suspend fun plan(start: Cell, heading: TiltAngle, isTriedOut: Boolean = false): PathSearch {
            val appeared = obstacles.drop(seen)
            seen = obstacles.size
            val area = area(start)
            val about = { "$start, $heading -> $goal, $obstacles" }

            val search = planner.plan(start, heading, area, appeared)
            val path = search.path
            val expected = cost(aStar.plan(start, heading, area, appeared).path, heading)
            assertSameValue(expected, cost(path, heading), about)
            if (isTriedOut) {
                val quarter = (heading.degrees / 90).toInt()
                val best = cheapest(start, goal, quarter) { x, y -> area.contains(x, y) && Cell(x, y) !in obstacles }
                assertSameValue(best, expected, about)
            }
            if (path.isNotEmpty()) {
                assertEquals(start.centre, path.first())
                assertEquals(goal.centre, path.last())
                path.zipWithNext().forEach { (a, b) ->
                    assertSameValue(1, abs(a.x - b.x).toInt() + abs(a.y - b.y).toInt(), about)
                }
                assertSameValue(null, path.find { Cell(it.x.toInt(), it.y.toInt()) in obstacles }, about)
            }
            val explored = search.explored.centres
            assertEquals(explored.size, explored.toSet().size)
            assertSameValue(null, explored.find { Cell(it.x.toInt(), it.y.toInt()) in obstacles }, about)
            checkMemory(about)
            return search
        }

        /** Both costs of every state agree with its neighbours, and the queue has exactly those that differ. */
        private fun checkMemory(about: () -> String) {
            val search = planner.search!!
            val memory = search.memory
            fun isFree(cell: Cell) = search.area.contains(cell.x, cell.y) && cell !in obstacles
            fun costOf(cell: Cell, heading: Int) = memory.cost[memory.area.toIndex(cell.x, cell.y) * 4 + heading]
            var queued = 0
            for (x in memory.area.minX..memory.area.maxX) {
                for (y in memory.area.minY..memory.area.maxY) {
                    val cell = Cell(x, y)
                    val index = memory.area.toIndex(x, y)
                    assertSameValue(isFree(cell), memory.isFree[index], about)
                    for (heading in 0..3) {
                        val ahead = Cell(x + STEP_X[heading], y + STEP_Y[heading])
                        val next = when {
                            !isFree(cell) -> NO_WAY
                            cell == goal -> 0
                            else -> minOf(
                                costOf(cell, (heading + 1) % 4) + TURN_COST,
                                costOf(cell, (heading + 3) % 4) + TURN_COST,
                                if (isFree(ahead)) costOf(ahead, heading) + 1 else NO_WAY,
                                NO_WAY,
                            )
                        }
                        val state = index * 4 + heading
                        assertSameValue(next, memory.nextCost[state]) { "$cell, $heading: ${about()}" }
                        assertSameValue(memory.cost[state] != next, state in memory.queue, about)
                        if (state in memory.queue) queued++
                    }
                }
            }
            assertSameValue(queued, memory.queue.size, about)
        }
    }

    /** Describes a failure only if there is one: there are millions of checks. */
    private fun assertSameValue(expected: Any?, actual: Any?, about: () -> String) {
        if (expected != actual) assertEquals(about(), expected, actual)
    }

    private fun degrees(degrees: Double) = TiltAngle.ofDegrees(degrees)

    private fun Random.heading() = degrees(if (nextBoolean()) nextInt(4) * 90.0 else nextDouble(360.0))

    /** A free cell of the square with [size], or a little outside of it. */
    private fun Random.freeCell(world: World, size: Int) =
        generateSequence { Cell(nextInt(-2, size + 2), nextInt(-2, size + 2)) }.first { it !in world.obstacles }

    private fun Random.addObstacles(world: World, size: Int, count: Int) = repeat(count) {
        val cell = Cell(nextInt(-2, size + 2), nextInt(-2, size + 2))
        if (cell != world.goal) world.obstacles += cell
    }

    @Test
    fun `GIVEN random moves and obstacles THEN every path costs as much as the one of A star`() = runBlocking {
        val random = Random(1)
        var reachable = 0
        var unreachable = 0
        repeat(3_000) {
            val size = random.nextInt(4, 13)
            val world = World(Cell(random.nextInt(size), random.nextInt(size)))
            random.addObstacles(world, size, random.nextInt(2 * size * size))
            repeat(8) {
                val path = world.plan(random.freeCell(world, size), random.heading()).path
                if (path.isEmpty()) unreachable++ else reachable++
                random.addObstacles(world, size, random.nextInt(6))
            }
        }
        assertTrue("$reachable and $unreachable", reachable > 5_000 && unreachable > 2_000)
    }

    @Test
    fun `GIVEN random moves and obstacles THEN no path is cheaper`() = runBlocking {
        val random = Random(2)
        repeat(60) {
            val size = random.nextInt(3, 8)
            val world = World(Cell(random.nextInt(size), random.nextInt(size)))
            repeat(5) {
                random.addObstacles(world, size, random.nextInt(size))
                world.plan(random.freeCell(world, size), degrees(random.nextInt(4) * 90.0), isTriedOut = true)
            }
        }
    }

    @Test
    fun `GIVEN a robot that sees a cell ahead and follows the path THEN it reaches the goal`() = runBlocking {
        val random = Random(3)
        var steps = 0
        repeat(60) {
            val size = 30
            val walls = List(size * size / 4) { Cell(random.nextInt(size), random.nextInt(size)) }.toSet()
            fun freeCell() =
                generateSequence { Cell(random.nextInt(size), random.nextInt(size)) }.first { it !in walls }
            val world = World(freeCell())
            var robot = freeCell()
            var heading = random.heading()
            while (robot != world.goal) {
                world.obstacles += walls.filter { abs(it.x - robot.x) <= 1 && abs(it.y - robot.y) <= 1 }
                val path = world.plan(robot, heading).path
                if (path.isEmpty()) break
                val next = Cell(path[1].x.toInt(), path[1].y.toInt())
                val ahead = (0..3).first { robot.x + STEP_X[it] == next.x && robot.y + STEP_Y[it] == next.y }
                heading = degrees(ahead * 90.0)
                robot = next
                steps++
            }
        }
        assertTrue("$steps", steps > 1_000)
    }

    @Test
    fun `GIVEN nothing new THEN nothing is looked at again`() = runBlocking {
        val world = World(Cell(20, 3))
        (-5..5).forEach { world.obstacles += Cell(10, it) }
        val first = world.plan(Cell(0, 0), degrees(0.0))
        assertTrue(first.explored.centres.containsAll(first.path.drop(1)))

        val again = world.plan(Cell(0, 0), degrees(0.0))

        assertEquals(first.path, again.path)
        assertEquals(emptyList<Point>(), again.explored.centres)
    }

    @Test
    fun `GIVEN a new obstacle near the robot THEN less is looked at than in a search from the beginning`() =
        runBlocking {
            val random = Random(4)
            var again = 0
            var fromBeginning = 0
            repeat(20) {
                val world = World(Cell(50, 50))
                random.addObstacles(world, 60, 1_000)
                world.obstacles -= Cell(5, 5)
                val path = world.plan(Cell(5, 5), degrees(0.0)).path
                if (path.isEmpty()) return@repeat
                world.obstacles += Cell(path[3].x.toInt(), path[3].y.toInt())

                val explored = world.plan(Cell(5, 5), degrees(0.0)).explored.centres.size

                again += explored
                fromBeginning += World(Cell(50, 50)).run {
                    obstacles += world.obstacles
                    plan(Cell(5, 5), degrees(0.0)).explored.centres.size
                }
            }
            assertTrue("$again and $fromBeginning", again > 0 && again < fromBeginning / 3)
        }

    @Test
    fun `GIVEN the cells of a search THEN the next one does not change them`() = runBlocking {
        val world = World(Cell(5, 0))
        val explored = world.plan(Cell(0, 0), degrees(0.0)).explored
        // Far enough to move the memory
        (-30..30).forEach { world.obstacles += Cell(3, it) }

        world.plan(Cell(0, 0), degrees(0.0))

        val centres = explored.centres
        assertTrue("$centres", Point(5, 0) in centres)
        assertTrue("$centres", centres.all { it.x in -1.0..6.0 && it.y in -1.0..1.0 })
    }

    @Test
    fun `GIVEN robot at the goal THEN the path is this cell, and later ones are right too`() = runBlocking {
        val world = World(Cell(3, 3))

        assertEquals(listOf(Point(3, 3)), world.plan(Cell(3, 3), degrees(12.0)).path)
        (0..6).forEach { world.obstacles += Cell(5, it) }

        assertEquals(Point(8, 3), world.plan(Cell(8, 3), degrees(45.0)).path.first())
    }

    @Test
    fun `GIVEN closed goal THEN there is no path, wherever the robot goes`() = runBlocking {
        val world = World(Cell(0, 0))
        world.plan(Cell(10, 0), degrees(0.0))
        for (x in -2..2) for (y in -2..2) if (maxOf(abs(x), abs(y)) == 2) world.obstacles += Cell(x, y)

        assertTrue(world.plan(Cell(10, 0), degrees(0.0)).path.isEmpty())
        assertTrue(world.plan(Cell(-10, 40), degrees(33.0)).path.isEmpty())
        assertTrue(world.plan(Cell(1, 1), degrees(33.0)).path.isNotEmpty())
    }

    @Test
    fun `GIVEN more cells than it may remember THEN it begins again and still finds the path`() = runBlocking {
        val world = World(Cell(0, 0), maxCells = 200)
        world.obstacles += Cell(3, 0)
        world.plan(Cell(20, 0), degrees(0.0))
        val first = world.planner.search
        world.plan(Cell(19, 0), degrees(0.0))
        assertSame(first, world.planner.search)

        // Together both ways would need an area of 23x23
        world.plan(Cell(0, 20), degrees(0.0))

        assertNotSame(first, world.planner.search)
        assertTrue(world.planner.search!!.area.cells <= 200)
    }

    @Test
    fun `GIVEN cancelled search THEN it stops on the way`() {
        val planner = DStarLitePlanner(Cell(0, 0))
        val wall = (-100..100).map { Cell(it, 150) }
        var result: Result<PathSearch>? = null

        runBlocking {
            launch {
                cancel()
                result = runCatching { planner.plan(Cell(0, 300), degrees(0.0), Area(-101, -1, 203, 303), wall) }
            }
        }

        assertTrue("$result", result!!.exceptionOrNull() is CancellationException)
    }
}
