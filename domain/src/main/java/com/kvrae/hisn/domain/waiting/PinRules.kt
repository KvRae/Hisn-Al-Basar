package com.kvrae.hisn.domain.waiting

/** The trusted person's PIN: what it may look like, and how often it can be guessed. */
object PinRules {
    val LENGTH = 4..8
    private const val FREE_TRIES = 5
    private const val PAUSE_MS = 15 * 60_000L

    /** Keyboards in Arabic may type ٠-٩. Both kinds must give the same PIN. */
    fun clean(typed: String): String =
        typed.filter(Char::isDigit).take(LENGTH.last).map { it.digitToInt() }.joinToString("")

    fun isValid(pin: String): Boolean = pin.length in LENGTH

    /** After five wrong tries, only one more is possible every 15 minutes. */
    fun canTry(wrongTries: Int, lastWrongAt: Long, now: Long): Boolean =
        wrongTries < FREE_TRIES || now - lastWrongAt !in 0 until PAUSE_MS
}
