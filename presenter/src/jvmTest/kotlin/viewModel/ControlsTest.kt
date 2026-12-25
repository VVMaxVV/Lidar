package viewModel

import model.Motion
import model.sealedClass.Movements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

internal class ControlsTest {
    private val time = TestTimeSource()
    private val controls = Controls(time)

    @Test
    fun `GIVEN tap that ended long before the first step THEN it moves the robot once`() {
        controls.press(Movements.MoveForward)
        controls.release(Movements.MoveForward)
        time += 200.milliseconds

        assertEquals(Motion(forward = 1.0), controls.getMotion())
        assertNull(controls.getMotion())
    }

    @Test
    fun `GIVEN short tap THEN it lasts for the shortest time`() {
        controls.press(Movements.RotateClockwise)
        controls.release(Movements.RotateClockwise)

        assertEquals(Motion(turn = -1.0), controls.getMotion())
        time += 49.milliseconds
        assertEquals(Motion(turn = -1.0), controls.getMotion())
        time += 1.milliseconds
        assertNull(controls.getMotion())
    }

    @Test
    fun `GIVEN second tap between two steps THEN it moves the robot too`() {
        controls.press(Movements.MoveForward)
        controls.release(Movements.MoveForward)
        assertEquals(Motion(forward = 1.0), controls.getMotion())
        time += 45.milliseconds

        controls.press(Movements.MoveForward)
        controls.release(Movements.MoveForward)
        time += 5.milliseconds

        assertEquals(Motion(forward = 1.0), controls.getMotion())
        time += 45.milliseconds
        assertNull(controls.getMotion())
    }
}
