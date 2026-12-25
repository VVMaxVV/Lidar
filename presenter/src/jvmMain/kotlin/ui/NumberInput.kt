package ui

/** The number typed into a counter, or null while the text is not a number yet. */
internal fun parseNumber(text: String, format: NumberFormat): Double? = when (format) {
    NumberFormat.IntegerFormat -> text.toIntOrNull()?.toDouble()
    is NumberFormat.Decimal -> text.toDoubleOrNull()?.takeIf { it.isFinite() }
}
