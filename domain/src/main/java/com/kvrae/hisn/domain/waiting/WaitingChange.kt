package com.kvrae.hisn.domain.waiting

/**
 * What a waiting change is about. The names are stored, so don't rename them. All but PROTECTION only come
 * from older versions.
 */
enum class Choice { PROTECTION, STRICTNESS, THOROUGH, BLUR, TRUSTED_APP, SITES, WAIT, PRAYERS, TEXT }

/**
 * A choice that weakens protection and hasn't happened yet. [value] is what was chosen, if there is
 * more than one possibility, and [readyAt] is wall-clock time, so it survives a restart.
 */
data class WaitingChange(val choice: Choice, val value: String, val readyAt: Long) {
    /** Asking for the same thing again doesn't start the wait again. */
    fun isSameAs(other: WaitingChange) = choice == other.choice && value == other.value

    /** Only one change per choice can wait, but several apps can. */
    fun replaces(other: WaitingChange) =
        choice == other.choice && (choice != Choice.TRUSTED_APP || value == other.value)

    fun encode() = "${choice.name}|$value|$readyAt"

    companion object {
        fun decode(text: String): WaitingChange? {
            val parts = text.split('|')
            if (parts.size != 3) return null
            val choice = Choice.entries.find { it.name == parts[0] } ?: return null
            return WaitingChange(choice, parts[1], parts[2].toLongOrNull() ?: return null)
        }
    }
}
