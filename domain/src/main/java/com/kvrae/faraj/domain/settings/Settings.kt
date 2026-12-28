package com.kvrae.faraj.domain.settings

import com.kvrae.faraj.domain.detection.BlurTarget
import com.kvrae.faraj.domain.detection.Strictness

data class Settings(
    val language: Language = Language.ARABIC,
    val consented: Boolean = false,
    val enabled: Boolean = false,
    val strictness: Strictness = Strictness.STRICT,
    val thorough: Boolean = false,
    /** Blur pictures of people, but leave the app open. */
    val blurPeople: Boolean = false,
    val blurTarget: BlurTarget = BlurTarget.EVERYONE,
    /** Optional setup steps the user says are done; Android gives us no way to check them. */
    val confirmedSteps: Set<String> = emptySet(),
    /** Screen protection has worked before, so if it is off now, it stopped. */
    val everStarted: Boolean = false,
    /** Packages that are never scanned. */
    val trustedApps: Set<String> = emptySet(),
    /** When recent banking breaks began, and when the current one ends (wall clock). */
    val breakStarts: Set<Long> = emptySet(),
    val breakUntil: Long = 0,
) {
    val active get() = consented && enabled
}
