package com.kvrae.hisn.domain.settings

import com.kvrae.hisn.domain.detection.BlurRule
import com.kvrae.hisn.domain.detection.BlurStrength
import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.detection.Strictness
import com.kvrae.hisn.domain.waiting.WaitingChange

data class Settings(
    val language: Language = Language.ARABIC,
    val daylight: Daylight = Daylight.PHONE,
    val consented: Boolean = false,
    val enabled: Boolean = false,
    /** The story of the opening was told once. From then on, the app opens with its logo only. */
    val storyTold: Boolean = false,
    /** Whether Hisn may read the words on the screen. Null: not asked yet, so it may not. */
    val readText: Boolean? = null,
    val strictness: Strictness = Strictness.STRICT,
    val thorough: Boolean = false,
    /** Blur pictures of people, but leave the app open. */
    val blurPeople: Boolean = false,
    val blurTarget: BlurTarget = BlurTarget.EVERYONE,
    val blurStrength: BlurStrength = BlurStrength.MEDIUM,
    /** Cover more of what is around people. */
    val blurWide: Boolean = false,
    /** Always cover all of a picture that shows someone to blur. */
    val blurWhole: Boolean = false,
    /** Also cover people too small to tell women from men. */
    val blurSmall: Boolean = false,
    /** Optional setup steps the user says are done; Android gives us no way to check them. */
    val confirmedSteps: Set<String> = emptySet(),
    /** Screen protection has worked before, so if it is off now, it stopped. */
    val everStarted: Boolean = false,
    /** Packages that are never scanned. */
    val trustedApps: Set<String> = emptySet(),
    /** Sites the user added to the built-in list, as host names. */
    val ownSites: Set<String> = emptySet(),
    /** When recent banking breaks began, and when the current one ends (wall clock). */
    val breakStarts: Set<Long> = emptySet(),
    val breakUntil: Long = 0,
    /** How long a choice that weakens protection has to wait. 0 means that nothing waits. */
    val waitHours: Int = 0,
    /** A few prayers end a wait early. Otherwise it takes a hundred istighfar. */
    val prayersEndWait: Boolean = true,
    val waiting: List<WaitingChange> = emptyList(),
    /** Only in the build for GitHub: hold back uninstalling and Android's own switches. Ends with protection. */
    val strongLock: Boolean = false,
) {
    val active get() = consented && enabled
    val blurRule get() = BlurRule(blurTarget, small = blurSmall, wide = blurWide, whole = blurWhole)
}
