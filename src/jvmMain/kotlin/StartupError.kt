/**
 * What to tell the user when the application cannot start. Koin wraps a failure once for every
 * object that was being created, the reason is the innermost one.
 */
internal fun rootMessage(error: Throwable): String {
    val cause = generateSequence(error) { it.cause }.last()
    return cause.message ?: cause.toString()
}
