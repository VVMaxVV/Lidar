package factory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

internal class StateQueueTest {
    private val queue = StateQueue(STATES)
    private val expected = mutableMapOf<Int, Pair<Int, Int>>()

    private fun assertTop() {
        assertEquals(expected.size, queue.size)
        assertEquals(expected.isEmpty(), queue.isEmpty())
        if (expected.isEmpty()) return
        val (first, second) = expected.values.minWith(compareBy({ it.first }, { it.second }))
        assertEquals(first to second, expected[queue.top])
        assertFalse(queue.isTopLess(first, second))
        assertTrue(queue.isTopLess(first, second + 1) && queue.isTopLess(first + 1, 0))
    }

    @Test
    fun `GIVEN states that come, move and go THEN the smallest one is always at the top`() {
        val random = Random(1)
        repeat(20_000) {
            val state = random.nextInt(STATES)
            // Few different keys, so that many are equal
            val keys = random.nextInt(20) to random.nextInt(5)
            when (random.nextInt(if (it % 4_000 < 2_000) 8 else 3)) {
                0 -> {
                    queue.remove(state)
                    expected.remove(state)
                }

                1 -> if (!queue.isEmpty()) {
                    val top = queue.top
                    queue.remove(top)
                    expected.remove(top)
                }

                else -> {
                    queue.put(state, keys.first, keys.second)
                    expected[state] = keys
                }
            }
            assertTop()
            assertEquals(state in expected, state in queue)
        }
        val all = mutableMapOf<Int, Pair<Int, Int>>()
        queue.forEach { state, first, second -> all[state] = first to second }
        assertEquals(expected, all)
    }

    @Test
    fun `GIVEN keys as large as no way THEN they are after all the others`() {
        queue.put(1, NO_WAY + 5, NO_WAY)
        queue.put(2, 7, NO_WAY)
        queue.put(3, 7, 3)

        val order = List(3) { queue.top.also(queue::remove) }

        assertEquals(listOf(3, 2, 1), order)
        assertTrue(queue.isEmpty())
        assertFalse(1 in queue)
    }

    private companion object {
        const val STATES = 300
    }
}
