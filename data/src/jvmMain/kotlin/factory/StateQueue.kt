package factory

private const val ABSENT = -1
private const val FIRST_CAPACITY = 64

/**
 * A binary heap of states, ordered by the first key and then by the second one.
 * It knows the place of every state, so a state in it can be moved and removed.
 *
 * @param states all states are less than this
 */
internal class StateQueue(states: Int) {
    private val places = IntArray(states) { ABSENT }
    private var heap = IntArray(FIRST_CAPACITY)
    private var firstKeys = IntArray(FIRST_CAPACITY)
    private var secondKeys = IntArray(FIRST_CAPACITY)
    var size = 0
        private set

    /** The state with the smallest keys, only if the queue is not empty. */
    val top get() = heap[0]

    fun isEmpty() = size == 0

    fun isTopLess(first: Int, second: Int) = isLess(firstKeys[0], secondKeys[0], first, second)

    operator fun contains(state: Int) = places[state] != ABSENT

    /** Adds the state, or moves it if it is here already. */
    fun put(state: Int, first: Int, second: Int) {
        val known = places[state]
        if (known == ABSENT) {
            if (size == heap.size) grow()
            siftUp(size++, state, first, second)
        } else {
            replace(known, state, first, second)
        }
    }

    fun remove(state: Int) {
        val place = places[state]
        if (place == ABSENT) return
        places[state] = ABSENT
        size--
        if (place < size) replace(place, heap[size], firstKeys[size], secondKeys[size])
    }

    fun forEach(action: (state: Int, first: Int, second: Int) -> Unit) {
        for (place in 0 until size) action(heap[place], firstKeys[place], secondKeys[place])
    }

    /** Puts the state where another one, or itself with other keys, has been. */
    private fun replace(place: Int, state: Int, first: Int, second: Int) {
        if (place > 0 && isLess(first, second, (place - 1) / 2)) {
            siftUp(place, state, first, second)
        } else {
            siftDown(place, state, first, second)
        }
    }

    private fun siftUp(from: Int, state: Int, first: Int, second: Int) {
        var place = from
        while (place > 0) {
            val parent = (place - 1) / 2
            if (!isLess(first, second, parent)) break
            set(place, heap[parent], firstKeys[parent], secondKeys[parent])
            place = parent
        }
        set(place, state, first, second)
    }

    private fun siftDown(from: Int, state: Int, first: Int, second: Int) {
        var place = from
        while (true) {
            var child = 2 * place + 1
            if (child >= size) break
            if (child + 1 < size && isLess(firstKeys[child + 1], secondKeys[child + 1], child)) child++
            if (!isLess(firstKeys[child], secondKeys[child], first, second)) break
            set(place, heap[child], firstKeys[child], secondKeys[child])
            place = child
        }
        set(place, state, first, second)
    }

    private fun isLess(first: Int, second: Int, place: Int) = isLess(first, second, firstKeys[place], secondKeys[place])

    // Not packed into one number: a sum with "no way" would run into the other key.
    private fun isLess(first: Int, second: Int, otherFirst: Int, otherSecond: Int) =
        first < otherFirst || first == otherFirst && second < otherSecond

    private fun set(place: Int, state: Int, first: Int, second: Int) {
        heap[place] = state
        firstKeys[place] = first
        secondKeys[place] = second
        places[state] = place
    }

    private fun grow() {
        val capacity = heap.size * 2
        heap = heap.copyOf(capacity)
        firstKeys = firstKeys.copyOf(capacity)
        secondKeys = secondKeys.copyOf(capacity)
    }
}
