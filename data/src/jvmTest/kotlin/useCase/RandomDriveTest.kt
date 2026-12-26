package useCase

import model.LidarConfiguration
import model.Line
import model.PathAlgorithm
import model.Point
import model.Robot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import util.getDistance
import kotlin.math.roundToInt
import kotlin.random.Random

/** Whole drives of the autopilot: every goal that can be reached is reached, without touching anything on the way. */
@RunWith(Parameterized::class)
internal class RandomDriveTest(private val algorithm: PathAlgorithm) {
    private val rooms = Simulator().koin.get<GetLocationsUseCase>().execute().map { it.walls }

    // The outer walls of the locations hold everything, the first two are smaller
    private fun Random.point(location: Int) =
        Point(nextDouble(if (location == THIRD) -20.0 else -10.0, 10.0), nextDouble(-10.0, 20.0))

    private fun Random.freePoint(location: Int, walls: List<Line>) =
        generateSequence { point(location) }.first { point -> walls.all { getDistance(point, it) > Robot.RADIUS } }

    /** Cells that the robot can reach if it knows the whole map. */
    private fun getReachableCells(walls: List<Line>, from: Point): Set<Point> {
        fun cell(point: Point) = Point((point.x + 1e-6).roundToInt(), (point.y + 1e-6).roundToInt())
        val visited = walls.flatMap { wall ->
            (0..1000).map {
                val share = it / 1000.0
                cell(
                    wall.startPoint.movedBy(
                        (wall.endPoint.x - wall.startPoint.x) * share,
                        (wall.endPoint.y - wall.startPoint.y) * share,
                    ),
                )
            }
        }.toMutableSet()
        if (!visited.add(from)) return emptySet()
        val reached = mutableListOf(from)
        var next = 0
        while (next < reached.size) {
            val point = reached[next++]
            listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1).map { (x, y) -> Point(point.x + x, point.y + y) }
                .filter { it.x in -19.0..9.0 && it.y in -9.0..19.0 && visited.add(it) }
                .let(reached::addAll)
        }
        return reached.toSet()
    }

    private fun drive(
        location: Int,
        from: Point,
        heading: Double,
        goal: Point,
        lidar: LidarConfiguration? = defaultLidar,
        extraWalls: List<Line> = emptyList(),
    ): Simulator {
        val simulator = Simulator(algorithm)
        val drive = "$location: $from, $heading -> $goal, $lidar, $extraWalls"
        try {
            simulator.run {
                simulator.start(location, from, heading, lidar, extraWalls)
                simulator.drive(goal)
            }
            assertEquals(goal, simulator.point)
            simulator.checkSteps()
        } catch (e: Throwable) {
            throw AssertionError("$drive: $e", e)
        }
        return simulator
    }

    @Test
    fun `GIVEN any start and goal THEN the goal is reached in reasonable time`() {
        val random = Random(1)
        repeat(240) {
            val location = it % 3
            val from = random.freePoint(location, rooms[location])
            // A little more than the radius: the path keeps half a unit from what it has seen
            val goal = generateSequence { random.point(location) }
                .first { point -> rooms[location].all { wall -> getDistance(point, wall) > Robot.CLEARANCE + 0.01 } }

            val simulator = drive(location, from, random.nextDouble(360.0), goal)

            assertTrue("${simulator.time}", simulator.time.inWholeSeconds < 20)
            assertTrue("${simulator.searches} searches", simulator.searches < 60)
        }
    }

    @Test
    fun `GIVEN any lidar settings THEN the goal is reached`() {
        val random = Random(2)
        repeat(120) {
            val location = it % 3
            val lidar = if (it % 10 == 0) {
                null
            } else {
                LidarConfiguration(
                    random.nextInt(1, 33),
                    random.nextDouble(16.0, 160.0),
                    listOf(1.0, 3.0, 50.0).random(random),
                )
            }
            val goal = random.freePoint(location, rooms[location]).let { point ->
                Point(point.x.toInt(), point.y.toInt())
            }
            if (rooms[location].any { wall -> getDistance(goal, wall) < 1 }) return@repeat

            drive(location, random.freePoint(location, rooms[location]), random.nextDouble(360.0), goal, lidar)
        }
    }

    @Test
    fun `GIVEN robot in front of the end of a wall THEN it reaches every goal`() {
        for (location in listOf(SECOND, THIRD)) {
            getReachableCells(rooms[location], Point(7, 7)).filterIndexed { index, _ -> index % 5 == 0 }.forEach {
                drive(location, Point(7, 7), 90.0, it)
            }
        }
    }

    @Test
    fun `GIVEN random walls THEN every goal that can be reached is reached`() {
        val random = Random(3)
        var drives = 0
        repeat(400) {
            val location = it % 3
            val extraWalls = List(random.nextInt(1, 6)) {
                val start = Point(random.nextInt(-10, 11), random.nextInt(-10, 21))
                val length = random.nextInt(1, 12).toDouble()
                if (random.nextBoolean()) {
                    // Along the axes there are gaps of exactly one cell
                    Line(start, if (random.nextBoolean()) start.movedBy(length, 0.0) else start.movedBy(0.0, length))
                } else {
                    Line(start, start.atDistance(length, random.nextDouble(360.0)))
                }
            }
            val walls = rooms[location] + extraWalls
            val from = random.freePoint(location, walls).let { point ->
                Point(point.x.roundToInt(), point.y.roundToInt())
            }
            val goal = getReachableCells(walls, from).randomOrNull(random) ?: return@repeat

            val lidar = if (it % 4 == 0) LidarConfiguration(2, 160.0, 5.0) else defaultLidar
            drive(location, from, random.nextInt(4) * 90.0, goal, lidar, extraWalls)
            drives++
        }
        assertTrue("$drives drives", drives > 250)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun algorithms() = PathAlgorithm.entries
    }
}
