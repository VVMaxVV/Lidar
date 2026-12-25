package repository

import factory.PathFactory
import kotlinx.coroutines.runBlocking
import model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal class PathRepositoryImplTest {
    private val repository = PathRepositoryImpl(PathFactory())

    @Test
    fun `GIVEN fractional start more than 1 away from the goal THEN the path has a step to make`() = runBlocking {
        // Cutting off the fraction would put this start into the goal cell
        val path = repository.getPath(Point(-4.17, 0.98), Point(-5, 0))

        assertTrue(path.size >= 2)
        assertEquals(Point(-5.0, 0.0), path.last())
    }

    @Test
    fun `GIVEN points far from the origin THEN the path is found around the wall`() = runBlocking {
        repository.addObstacle((-5..5).map { Point(500, it) })

        val path = repository.getPath(Point(490, 0), Point(510, 0))

        // 20 steps across and 6 around each way
        assertEquals(33, path.size)
        assertEquals(Point(510.0, 0.0), path.last())
    }

    @Test
    fun `GIVEN goal too far to search THEN there is no path`() = runBlocking {
        listOf(
            Point(2_000_000_000, 2_000_000_000),
            Point(Int.MAX_VALUE, 0),
            Point(Int.MIN_VALUE, 0),
            Point(0, Int.MIN_VALUE),
        ).forEach { goal -> assertTrue(repository.getPath(Point(0, 0), goal).isEmpty()) }
    }

    @Test
    fun `GIVEN coordinate just below a whole number THEN it belongs to the nearest cell`() = runBlocking {
        val path = repository.getPath(Point(-4e-8, 0.0), Point(2, 0))

        assertEquals(Point(0.0, 0.0), path.first())
        assertEquals(3, path.size)
    }
}
