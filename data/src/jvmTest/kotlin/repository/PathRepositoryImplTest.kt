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
    fun `GIVEN coordinate just below a whole number THEN it belongs to the nearest cell`() = runBlocking {
        val path = repository.getPath(Point(-4e-8, 0.0), Point(2, 0))

        assertEquals(Point(0.0, 0.0), path.first())
        assertEquals(3, path.size)
    }
}
