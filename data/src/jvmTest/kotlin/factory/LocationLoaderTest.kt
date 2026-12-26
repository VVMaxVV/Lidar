package factory

import model.Line
import model.Point
import model.Position
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

internal class LocationLoaderTest {
    private val room = "name: room\nstart: 1 -2.5 90\nwall: 0 0 1 0"

    private fun errorOf(text: String) =
        assertThrows(IllegalArgumentException::class.java) { parseLocation("room.txt", text) }.message

    private fun loadErrorOf(vararg files: Pair<String, String>) =
        assertThrows(IllegalArgumentException::class.java) { loadLocations(mapOf(*files)::get) }.message

    @Test
    fun `GIVEN the shipped files THEN the four samples are loaded in order`() {
        val locations = loadLocations()

        val names = listOf("first sample", "second sample", "third sample", "fourth sample")
        assertEquals(names, locations.map { it.name })
        assertEquals(listOf(4, 5, 7, 54), locations.map { it.walls.size })
        locations.forEach { assertEquals(Position(Point(0, 0), TiltAngle.ofDegrees(0.0)), it.start) }
    }

    @Test
    fun `GIVEN comments, blank lines, Windows line ends and a byte order mark THEN they are skipped`() {
        val text = "\uFEFF# A room\r\n\r\nname: a room # one\r\nstart:\t1   -2.5\r\nwall: 0 0 1 0\r\n"

        val location = parseLocation("room.txt", text)

        assertEquals("a room", location.name)
        assertEquals(Position(Point(1.0, -2.5), TiltAngle.ofDegrees(0.0)), location.start)
        assertEquals(listOf(Line(Point(0, 0), Point(1, 0))), location.walls)
    }

    @Test
    fun `GIVEN a heading THEN the start has it`() {
        assertEquals(TiltAngle.ofDegrees(90.0), parseLocation("room.txt", room).start.currentTiltAngle)
    }

    @Test
    fun `GIVEN a wrong line THEN the error names the file and the line`() {
        assertEquals("room.txt:4: wall needs 4 numbers, but got 3", errorOf("$room\nwall: 1 2 3"))
        assertEquals("room.txt:4: wrong number 'x'", errorOf("$room\nwall: 1 2 x 4"))
        assertEquals("room.txt:4: wrong number 'NaN'", errorOf("$room\nwall: 1 2 NaN 4"))
        assertEquals("room.txt:4: wrong number '1e9'", errorOf("$room\nwall: 1 2 1e9 4"))
        assertEquals("room.txt:4: the wall has no length", errorOf("$room\nwall: 1 2 1 2"))
        assertEquals("room.txt:4: unknown key 'door'", errorOf("$room\ndoor: 1 2"))
        assertEquals("room.txt:4: expected 'key: value', but got 'wall 1 2 3 4'", errorOf("$room\nwall 1 2 3 4"))
        assertEquals("room.txt:4: the name is set twice", errorOf("$room\nname: other"))
        assertEquals("room.txt:4: the start is set twice", errorOf("$room\nstart: 0 0"))
        assertEquals("room.txt:1: the name is empty", errorOf("name:"))
        assertEquals("room.txt:1: start needs x, y and optionally a heading, but got '1'", errorOf("start: 1"))
    }

    @Test
    fun `GIVEN a start that touches a wall THEN it is rejected only if the robot does not fit`() {
        fun room(start: String) = "name: room\nstart: $start\nwall: -5 0.3 5 0.3"

        for (start in listOf("0 0.3", "0 0.6", "5.3 0.3")) {
            assertEquals("room.txt:2: the start is too close to a wall", errorOf(room(start)))
        }
        // Exactly the radius away, although 0.7 - 0.3 is a little less than 0.4
        for (start in listOf("0 0.7", "0 -0.1", "5.4 0.3")) parseLocation("room.txt", room(start))
    }

    @Test
    fun `GIVEN a missing part THEN the error says which`() {
        assertEquals("room.txt: the name is missing", errorOf("start: 0 0\nwall: 0 0 1 0"))
        assertEquals("room.txt: the start is missing", errorOf("name: room\nwall: 0 0 1 0"))
        assertEquals("room.txt: there are no walls", errorOf("name: room\nstart: 0 0"))
    }

    @Test
    fun `GIVEN a wrong index THEN the error says what is wrong`() {
        assertEquals("index.txt is not found", loadErrorOf())
        assertEquals("index.txt: no locations are listed", loadErrorOf("index.txt" to "# nothing"))
        assertEquals("index.txt:2: b.txt is not found", loadErrorOf("index.txt" to "a.txt\nb.txt", "a.txt" to room))
        assertEquals(
            "index.txt: several locations are named room",
            loadErrorOf("index.txt" to "a.txt\nb.txt", "a.txt" to room, "b.txt" to room),
        )
    }
}
