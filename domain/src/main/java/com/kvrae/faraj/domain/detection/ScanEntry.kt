package com.kvrae.faraj.domain.detection

/** What Faraj did after looking at the screen. */
enum class Outcome { CLEAR, LOOKED_AGAIN, CLOSED }

/** One look at the screen of [app], a package name, at the wall clock time [at]. */
data class ScanEntry(val id: Long, val app: String, val at: Long, val outcome: Outcome)

/** Joins looks in a row at the same app with the same outcome; the newest one stands for them. */
fun List<ScanEntry>.inShort(): List<ScanEntry> = filter { it.outcome != Outcome.LOOKED_AGAIN }
    .let { all ->
        all.filterIndexed { i, entry ->
            i == 0 || all[i - 1].app != entry.app || all[i - 1].outcome != entry.outcome
        }
    }
