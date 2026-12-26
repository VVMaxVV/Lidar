package factory

import model.Cell
import model.TiltAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal class StartEstimateTest {
    private val start = Cell(5, 5)

    @Test
    fun `GIVEN free cells THEN the estimate is the real cost`() {
        for (heading in 0..3) {
            val estimate = StartEstimate(start, TiltAngle.ofDegrees(heading * 90.0))
            val costs = cheapestCosts(start, heading) { x, y -> x in 0..10 && y in 0..10 }
            for (x in 2..8) {
                for (y in 2..8) {
                    // The last turn is a part of it
                    for (last in 0..3) assertEquals(costs[Cell(x, y) to last], estimate.costTo(x, y, last))
                }
            }
        }
    }

    @Test
    fun `GIVEN any heading THEN the estimate falls by no more than the cost of the way`() {
        for (degrees in 0 until 360 step 7) {
            val estimate = StartEstimate(start, TiltAngle.ofDegrees(degrees.toDouble()))
            for (x in 0..10) {
                for (y in 0..10) {
                    for (last in 0..3) {
                        val here = estimate.costTo(x, y, last)
                        assertTrue(here >= 0)
                        assertTrue(estimate.costTo(x, y, (last + 1) % 4) <= here + TURN_COST)
                        assertTrue(estimate.costTo(x, y, (last + 3) % 4) <= here + TURN_COST)
                        assertTrue(estimate.costTo(x + STEP_X[last], y + STEP_Y[last], last) <= here + 1)
                    }
                }
            }
        }
    }
}
