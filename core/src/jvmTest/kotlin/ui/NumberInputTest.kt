package ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

internal class NumberInputTest {
    @Test
    fun `GIVEN unfinished or wrong text THEN there is no number`() {
        listOf("", "-", "abc", "4.5").forEach { assertNull(parseNumber(it, NumberFormat.IntegerFormat)) }
        listOf("", ".", "NaN", "Infinity").forEach { assertNull(parseNumber(it, NumberFormat.Decimal(2))) }
    }

    @Test
    fun `GIVEN a number THEN it is read as it is`() {
        assertEquals(4.0, parseNumber("4", NumberFormat.IntegerFormat)!!, 0.0)
        assertEquals(4.5, parseNumber("4.5", NumberFormat.Decimal(2))!!, 0.0)
    }
}
