package com.kvrae.hisn.domain.waiting

import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.detection.Strictness
import com.kvrae.hisn.domain.settings.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaitingTimeTest {
    private val hour = 60 * 60_000L
    private val now = 1_000 * hour
    private val day = Settings(
        consented = true, enabled = true, strictness = Strictness.BALANCED, thorough = true,
        blurPeople = true, trustedApps = setOf("bank"), waitHours = 24, prayersEndWait = false,
        readText = true
    )

    private fun Settings.change(at: Long = now, change: (Settings) -> Settings) =
        WaitingTime.guard(this, change(this), at)

    private fun Settings.later(hours: Int) =
        WaitingTime.apply(this, WaitingTime.due(this, now + hours * hour))

    @Test fun nothingWaitsUnlessTheUserWantsIt() {
        val off = day.copy(waitHours = 0).change { it.copy(enabled = false) }
        assertFalse(off.enabled)
        assertTrue(off.waiting.isEmpty())
    }

    @Test fun turningOffHappensAfterTheWait() {
        val asked = day.change { it.copy(enabled = false) }
        assertTrue(asked.enabled)
        assertTrue(asked.later(23).enabled)
        assertFalse(asked.later(24).enabled)
        assertTrue(asked.later(24).waiting.isEmpty())
    }

    @Test fun strongerChoicesHappenAtOnce() {
        val stronger = day.copy(blurTarget = BlurTarget.MEN).change {
            it.copy(
                strictness = Strictness.STRICT, blurTarget = BlurTarget.EVERYONE,
                trustedApps = emptySet()
            )
        }
        assertEquals(Strictness.STRICT, stronger.strictness)
        assertEquals(BlurTarget.EVERYONE, stronger.blurTarget)
        assertTrue(stronger.trustedApps.isEmpty())
        assertTrue(stronger.waiting.isEmpty())
    }

    @Test fun everyWeakerChoiceWaits() {
        val asked = day.change {
            it.copy(
                enabled = false, strictness = Strictness.RELAXED, thorough = false, blurPeople = false,
                trustedApps = setOf("bank", "other"), readText = false
            )
        }
        assertEquals(day, asked.copy(waiting = emptyList()))
        assertEquals(Choice.entries - setOf(Choice.SITES, Choice.WAIT, Choice.PRAYERS), asked.waiting.map { it.choice }.sorted())
        val done = asked.later(24)
        assertFalse(done.enabled || done.thorough || done.blurPeople)
        assertEquals(Strictness.RELAXED, done.strictness)
        assertEquals(setOf("bank", "other"), done.trustedApps)
        assertEquals(false, done.readText)
    }

    @Test fun theWaitIsLockedWhileProtectionIsOn() {
        for (hours in listOf(0, 1, 72)) {
            val tried = day.change { it.copy(waitHours = hours, prayersEndWait = true) }
            assertEquals(day, tried)
        }
        val none = day.copy(waitHours = 0)
        assertEquals(none, none.change { it.copy(waitHours = 24) })
        assertEquals("not while turning off either", 24, day.change { it.copy(enabled = false, waitHours = 0) }.waitHours)
    }

    @Test fun theWaitCanBeChangedAtOnceWhileProtectionIsOff() {
        val off = day.copy(enabled = false)
        for (hours in listOf(0, 1, 72)) {
            val changed = off.change { it.copy(waitHours = hours, prayersEndWait = true) }
            assertEquals(hours, changed.waitHours)
            assertTrue(changed.prayersEndWait)
            assertTrue(changed.waiting.isEmpty())
        }
    }

    @Test fun blurringOthersInsteadIsWeakerToo() {
        val asked = day.copy(blurTarget = BlurTarget.WOMEN).change { it.copy(blurTarget = BlurTarget.MEN) }
        assertEquals(BlurTarget.WOMEN, asked.blurTarget)
        assertEquals(BlurTarget.MEN, asked.later(24).blurTarget)
        // While nobody is blurred, whom to blur is only a preparation.
        val free = day.copy(blurPeople = false).change { it.copy(blurTarget = BlurTarget.MEN) }
        assertEquals(BlurTarget.MEN, free.blurTarget)
    }

    @Test fun askingAgainKeepsTheFirstTime() {
        val twice = day.change { it.copy(enabled = false) }.change(now + hour) { it.copy(enabled = false) }
        assertEquals(now + 24 * hour, twice.waiting.single().readyAt)
    }

    @Test fun anotherChoiceStartsANewWait() {
        val strict = day.copy(strictness = Strictness.STRICT)
        val changed = strict.change { it.copy(strictness = Strictness.BALANCED) }
            .change(now + hour) { it.copy(strictness = Strictness.RELAXED) }
        assertEquals(now + 25 * hour, changed.waiting.single().readyAt)
        assertEquals("RELAXED", changed.waiting.single().value)
    }

    @Test fun gettingStrongerForgetsTheWeakerWish() {
        val changed = day.change { it.copy(strictness = Strictness.RELAXED) }
            .change { it.copy(strictness = Strictness.STRICT) }
        assertTrue(changed.waiting.isEmpty())
        assertEquals(Strictness.STRICT, changed.strictness)
    }

    @Test fun endingTheWaitEndsItForEverything() {
        // Asked for in an older version, when the wait could still be changed with protection on.
        val asked = day.copy(waiting = listOf(WaitingChange(Choice.WAIT, "0", now + 24 * hour)))
            .change(now + 5 * hour) { it.copy(enabled = false) }
        val done = asked.later(24)
        assertEquals(0, done.waitHours)
        assertFalse(done.enabled)
    }

    @Test fun neverTrustsMoreAppsThanAllowed() {
        val asked = day.change { it.copy(trustedApps = it.trustedApps + ('a'..'f').map(Char::toString)) }
        assertEquals(WaitingTime.MAX_TRUSTED_APPS, asked.later(24).trustedApps.size)
    }

    @Test fun sitesWaitLikeTheRest() {
        val asked = WaitingTime.askForSitesOff(day, now)
        assertTrue(WaitingTime.due(asked, now + 23 * hour).isEmpty())
        assertEquals(Choice.SITES, WaitingTime.due(asked, now + 24 * hour).single().choice)
    }

    @Test fun aWrongClockDoesNotKeepAnyoneWaitingForYears() {
        val asked = day.change(now + 90_000 * hour) { it.copy(enabled = false) }
        assertEquals(now + 72 * hour, WaitingTime.fixClock(asked, now).waiting.single().readyAt)
    }

    @Test fun survivesBeingStored() {
        val change = WaitingChange(Choice.TRUSTED_APP, "com.example.bank", now)
        assertEquals(change, WaitingChange.decode(change.encode()))
        assertNull(WaitingChange.decode("SOMETHING||5"))
        assertNull(WaitingChange.decode("broken"))
    }

    @Test fun readingWordsStopsAfterTheWaitToo() {
        val asked = day.change { it.copy(readText = false) }
        assertEquals(true, asked.readText)
        assertEquals(false, asked.later(24).readText)
        assertEquals(true, day.copy(readText = null).change { it.copy(readText = true) }.readText)
    }
}
