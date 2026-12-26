package viewModel

import model.Motion
import model.sealedClass.Movements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import viewModel.ControlSource.KEYBOARD
import viewModel.ControlSource.PAD
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

internal class ControlsTest {
    private val time = TestTimeSource()
    private val controls = Controls(time)

    @Test
    fun `GIVEN tap that ended long before the first step THEN it moves the robot once`() {
        controls.press(Movements.MoveForward, KEYBOARD)
        controls.release(Movements.MoveForward, KEYBOARD)
        time += 200.milliseconds

        assertEquals(Motion(forward = 1.0), controls.getMotion())
        assertNull(controls.getMotion())
    }

    @Test
    fun `GIVEN short tap THEN it lasts for the shortest time`() {
        controls.press(Movements.RotateClockwise, KEYBOARD)
        controls.release(Movements.RotateClockwise, KEYBOARD)

        assertEquals(Motion(turn = -1.0), controls.getMotion())
        time += 49.milliseconds
        assertEquals(Motion(turn = -1.0), controls.getMotion())
        time += 1.milliseconds
        assertNull(controls.getMotion())
    }

    @Test
    fun `GIVEN second tap between two steps THEN it moves the robot too`() {
        controls.press(Movements.MoveForward, KEYBOARD)
        controls.release(Movements.MoveForward, KEYBOARD)
        assertEquals(Motion(forward = 1.0), controls.getMotion())
        time += 45.milliseconds

        controls.press(Movements.MoveForward, KEYBOARD)
        controls.release(Movements.MoveForward, KEYBOARD)
        time += 5.milliseconds

        assertEquals(Motion(forward = 1.0), controls.getMotion())
        time += 45.milliseconds
        assertNull(controls.getMotion())
    }

    @Test
    fun `GIVEN the same control held twice WHEN one is released THEN the other still holds it`() {
        for ((first, second) in listOf(KEYBOARD to PAD, PAD to KEYBOARD)) {
            controls.press(Movements.MoveForward, first)
            controls.press(Movements.MoveForward, second)
            controls.release(Movements.MoveForward, second)
            assertEquals(Motion(forward = 1.0), controls.getMotion())
            time += 200.milliseconds
            assertEquals(Motion(forward = 1.0), controls.getMotion())

            controls.release(Movements.MoveForward, first)
            assertNull(controls.getMotion())
        }
    }

    @Test
    fun `GIVEN the same control held twice WHEN all are released THEN a late release does not stop a new press`() {
        controls.press(Movements.MoveForward, PAD)
        controls.press(Movements.MoveForward, KEYBOARD)

        controls.releaseAll()
        assertNull(controls.getMotion())

        controls.press(Movements.MoveForward, KEYBOARD)
        controls.release(Movements.MoveForward, PAD)
        controls.getMotion()
        time += 200.milliseconds
        assertEquals(Motion(forward = 1.0), controls.getMotion())
    }
}
