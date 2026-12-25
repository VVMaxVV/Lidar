package service

import exception.RobotStuckException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import useCase.impl.FakeLidar
import useCase.impl.FakePositions
import useCase.impl.FakeScan
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlin.time.TimeSource

@OptIn(ExperimentalCoroutinesApi::class)
internal class SimulationLoopTest {
    private val start = Position(Point(0, 0), TiltAngle.ofDegrees(0.0))
    private val positions = FakePositions(start)
    private val lidar = FakeLidar()
    private val scan = FakeScan(positions, lidar)

    private fun loop(clock: TimeSource) = SimulationLoop(clock, positions, lidar, scan)

    @Test
    fun `GIVEN a second THEN there are about 60 steps that take it all`() = runTest {
        val steps = mutableListOf<Duration>()

        val job = launch { loop(testTimeSource).run { steps.add(it) } }
        advanceTimeBy(1.seconds)
        job.cancel()

        assertTrue("${steps.size}", steps.size in 58..63)
        assertEquals(1.0, steps.sumOf { it.inWholeMilliseconds } / 1000.0, 0.02)
    }

    @Test
    fun `GIVEN a long pause THEN its time is lost`() = runTest {
        val clock = TestTimeSource()
        val steps = mutableListOf<Duration>()

        loop(clock).run {
            steps.add(it)
            clock += 1.seconds
            steps.size < 3
        }

        assertEquals(listOf(Duration.ZERO, 50.milliseconds, 50.milliseconds), steps)
    }

    @Test
    fun `GIVEN system that wakes up late THEN the next pause is shorter but never left out`() = runTest {
        val clock = TestTimeSource()
        // How long the pause after each step really takes: 6 ms late, 6 ms late again, very late
        val pauses = listOf(22.milliseconds, 16.milliseconds, 1.seconds)
        val times = mutableListOf<Long>()

        loop(clock).run {
            times.add(currentTime)
            pauses.getOrNull(times.lastIndex)?.let { clock += it }
            times.size < 5
        }

        assertEquals(listOf(16L, 16L, 10L, 10L, 1L), (listOf(0L) + times).zipWithNext { from, to -> to - from })
    }

    @Test
    fun `GIVEN moved robot WHEN the movement ends in any way THEN there is one scan from its place`() = runTest {
        val stop = start.movedTo(Point(1, 1))

        loop(testTimeSource).run {
            positions.setCurrentPosition(stop)
            false
        }
        assertEquals(listOf<Position?>(stop), scan.scans)

        // Nothing has changed since the last scan
        loop(testTimeSource).run { false }
        assertEquals(1, scan.scans.size)

        val job = launch {
            loop(testTimeSource).run {
                positions.setCurrentPosition(start)
                true
            }
        }
        advanceTimeBy(100.milliseconds)
        job.cancel()
        job.join()
        assertEquals(listOf<Position?>(stop, start), scan.scans)

        val failure = runCatching {
            loop(testTimeSource).run {
                positions.setCurrentPosition(stop)
                throw RobotStuckException()
            }
        }.exceptionOrNull()
        assertTrue("$failure", failure is RobotStuckException)
        assertEquals(listOf<Position?>(stop, start, stop), scan.scans)
    }
}
