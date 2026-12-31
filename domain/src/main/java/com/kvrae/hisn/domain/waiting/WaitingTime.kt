package com.kvrae.hisn.domain.waiting

import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.detection.Strictness
import com.kvrae.hisn.domain.settings.Settings

/**
 * Helps the user through a weak moment: while protection is on, layers can be added but not weakened, only the level stays
 * free, and turning it off happens after the time the user chose beforehand. It never touches Android's own switches: Google
 * Play forbids keeping anyone from disabling or uninstalling an app. The build for GitHub offers a strong
 * lock for that, which always ends together with protection.
 */
object WaitingTime {
    val HOURS = listOf(1, 12, 24, 72)
    const val SUGGESTED_HOURS = 24
    const val MAX_TRUSTED_APPS = 5
    private const val HOUR_MS = 60 * 60_000L
    private const val BLUR_OFF = "OFF"

    /** What was chosen, other than the level, can only be changed while protection is off, and then at once. */
    fun isLocked(settings: Settings) = settings.enabled

    /** The settings after the user changed [old] into [wanted]: turning protection off may have to wait. */
    fun guard(old: Settings, wanted: Settings, now: Long): Settings {
        // What an older version left waiting would undo what the user chooses now.
        if (!isLocked(old)) return wanted.copy(waiting = emptyList())
        val new = wanted.withChoicesOf(old).forgettingWishesFor(old.strictness)
        if (new.enabled) return new
        if (old.waitHours == 0) return new.withProtectionOff()
        return new.copy(enabled = true).ask(Choice.PROTECTION, old.waitHours, now)
    }

    /** The changes whose time has come. Without a waiting time, nothing has to wait any longer. */
    fun due(settings: Settings, now: Long): List<WaitingChange> {
        val ready = settings.waiting.filter { it.readyAt <= now }
        val waitEnds = settings.waitHours == 0 || ready.any { it.choice == Choice.WAIT && it.value == "0" }
        return if (waitEnds) settings.waiting else ready
    }

    /** Makes the [changes] happen, whether they are due or the user ended the wait. */
    fun apply(settings: Settings, changes: List<WaitingChange>): Settings =
        changes.fold(settings) { result, change -> result.with(change) }
            .copy(waiting = settings.waiting - changes.toSet())

    /** If the phone's clock was wrong and got corrected, nothing may wait for years. */
    fun fixClock(settings: Settings, now: Long): Settings {
        val latest = now + HOURS.last() * HOUR_MS
        if (settings.waiting.none { it.readyAt > latest }) return settings
        return settings.copy(waiting = settings.waiting.map { it.copy(readyAt = minOf(it.readyAt, latest)) })
    }

    /** What an older version left waiting would undo a level chosen now. */
    private fun Settings.forgettingWishesFor(before: Strictness) =
        if (strictness == before) this else copy(waiting = waiting.filterNot { it.choice == Choice.STRICTNESS })

    /** Everything that is locked. The level is not, and what is still off can be turned on, because that only makes protection stronger. Reading words is not, as long as the user hasn't been asked about it. */
    private fun Settings.withChoicesOf(old: Settings) = copy(
        readText = old.readText ?: readText,
        thorough = old.thorough,
        trustedApps = old.trustedApps,
        ownSites = old.ownSites + ownSites,
        strongLock = old.strongLock || strongLock,
    ).withBlurOf(old).withWaitOf(old)

    private fun Settings.withBlurOf(old: Settings) = if (!old.blurPeople) this else copy(
        blurPeople = true,
        blurTarget = old.blurTarget,
        blurStrength = old.blurStrength,
        blurWide = old.blurWide,
        blurWhole = old.blurWhole,
        blurSmall = old.blurSmall,
    )

    private fun Settings.withWaitOf(old: Settings) =
        if (old.waitHours == 0) this else copy(waitHours = old.waitHours, prayersEndWait = old.prayersEndWait)

    /** Nothing may hold anybody back once protection is off. */
    private fun Settings.withProtectionOff() = copy(enabled = false, strongLock = false)

    private fun Settings.ask(choice: Choice, hours: Int, now: Long): Settings {
        val change = WaitingChange(choice, "", now + hours * HOUR_MS)
        if (waiting.any(change::isSameAs)) return this
        return copy(waiting = waiting.filterNot(change::replaces) + change)
    }

    /** Only turning protection off waits now; the rest comes from older versions. */
    private fun Settings.with(change: WaitingChange): Settings = when (change.choice) {
        Choice.PROTECTION -> withProtectionOff()
        Choice.STRICTNESS ->
            copy(strictness = Strictness.entries.find { it.name == change.value } ?: strictness)
        Choice.THOROUGH -> copy(thorough = false)
        Choice.BLUR ->
            if (change.value == BLUR_OFF) copy(blurPeople = false)
            else copy(blurTarget = BlurTarget.entries.find { it.name == change.value } ?: blurTarget)
        Choice.TRUSTED_APP ->
            if (trustedApps.size < MAX_TRUSTED_APPS) copy(trustedApps = trustedApps + change.value) else this
        Choice.SITES -> this
        Choice.WAIT -> copy(waitHours = change.value.toIntOrNull() ?: waitHours)
        Choice.PRAYERS -> copy(prayersEndWait = true)
        Choice.TEXT -> copy(readText = false)
    }
}
