package com.kvrae.hisn.domain.waiting

import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.detection.Strictness
import com.kvrae.hisn.domain.settings.Settings

/**
 * Helps the user through a weak moment: what makes protection stronger happens at once, what makes
 * it weaker happens after the time the user chose beforehand. It never touches Android's own
 * switches: Google Play forbids keeping anyone from disabling or uninstalling an app.
 */
object WaitingTime {
    val HOURS = listOf(1, 12, 24, 72)
    const val SUGGESTED_HOURS = 24
    const val MAX_TRUSTED_APPS = 5
    private const val HOUR_MS = 60 * 60_000L
    private const val BLUR_OFF = "OFF"

    /** The wait itself can only be changed while protection is off, and then at once. */
    fun isLocked(settings: Settings) = settings.enabled

    /** The settings after the user changed [old] into [wanted]; the weaker parts are left waiting. */
    fun guard(old: Settings, wanted: Settings, now: Long): Settings {
        val new = if (!isLocked(old)) wanted
        else wanted.copy(waitHours = old.waitHours, prayersEndWait = old.prayersEndWait)
        if (old.waitHours == 0) return new
        val weaker = weakerParts(old, new)
        val applied = weaker.fold(new) { settings, (choice, _) -> settings.keep(choice, old) }
        // Whoever just made something stronger no longer wants the weaker version of it.
        val stillWanted = old.waiting.filter { applied.valueOf(it.choice) == old.valueOf(it.choice) }
        return weaker.fold(applied.copy(waiting = stillWanted)) { settings, (choice, value) ->
            settings.ask(choice, value, old.waitHours, now)
        }
    }

    /** Site blocking keeps its own settings, so its page asks directly. */
    fun askForSitesOff(settings: Settings, now: Long): Settings =
        settings.ask(Choice.SITES, "", settings.waitHours, now)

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

    private fun Settings.ask(choice: Choice, value: String, hours: Int, now: Long): Settings {
        val change = WaitingChange(choice, value, now + hours * HOUR_MS)
        if (waiting.any(change::isSameAs)) return this
        return copy(waiting = waiting.filterNot(change::replaces) + change)
    }

    private fun weakerParts(old: Settings, new: Settings): List<Pair<Choice, String>> = buildList {
        if (old.enabled && !new.enabled) add(Choice.PROTECTION to "")
        if (new.strictness < old.strictness) add(Choice.STRICTNESS to new.strictness.name)
        if (old.thorough && !new.thorough) add(Choice.THOROUGH to "")
        if (old.readText == true && new.readText != true) add(Choice.TEXT to "")
        if (old.blurPeople) {
            if (!new.blurPeople) add(Choice.BLUR to BLUR_OFF)
            else if (new.blurTarget != old.blurTarget && new.blurTarget != BlurTarget.EVERYONE) {
                add(Choice.BLUR to new.blurTarget.name)
            }
        }
        (new.trustedApps - old.trustedApps).forEach { add(Choice.TRUSTED_APP to it) }
    }

    private fun Settings.keep(choice: Choice, old: Settings) = when (choice) {
        Choice.PROTECTION -> copy(enabled = true)
        Choice.STRICTNESS -> copy(strictness = old.strictness)
        Choice.THOROUGH -> copy(thorough = true)
        Choice.BLUR -> copy(blurPeople = true, blurTarget = old.blurTarget)
        Choice.TRUSTED_APP -> copy(trustedApps = trustedApps intersect old.trustedApps)
        Choice.SITES -> this
        Choice.WAIT -> copy(waitHours = old.waitHours)
        Choice.PRAYERS -> copy(prayersEndWait = false)
        Choice.TEXT -> copy(readText = true)
    }

    private fun Settings.with(change: WaitingChange): Settings = when (change.choice) {
        Choice.PROTECTION -> copy(enabled = false)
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

    private fun Settings.valueOf(choice: Choice): Any? = when (choice) {
        Choice.PROTECTION -> enabled
        Choice.STRICTNESS -> strictness
        Choice.THOROUGH -> thorough
        Choice.BLUR -> blurPeople to blurTarget
        Choice.WAIT -> waitHours
        Choice.PRAYERS -> prayersEndWait
        Choice.TEXT -> readText
        Choice.TRUSTED_APP, Choice.SITES -> null
    }
}
