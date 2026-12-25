package repository

import model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal class TrajectoryRepositoryImplTest {
    private val repository = TrajectoryRepositoryImpl()
    private val trajectory get() = repository.getTrajectory().value

    private fun add(numbers: IntRange) = numbers.forEach { repository.addPoint(Point(it, 0)) }

    @Test
    fun `GIVEN more points than the limit THEN the newest 512 are kept in order`() {
        add(1..512)
        assertEquals(Point(1, 0), trajectory.first())

        add(513..600)

        assertEquals((89..600).map { Point(it, 0) }, trajectory)
    }

    @Test
    fun `GIVEN cleared trajectory THEN it is empty and new points begin it again`() {
        add(1..3)
        val flow = repository.getTrajectory()

        repository.clearTrajectory()
        assertTrue(flow.value.isEmpty())

        add(4..4)
        assertEquals(listOf(Point(4, 0)), flow.value)
    }
}
