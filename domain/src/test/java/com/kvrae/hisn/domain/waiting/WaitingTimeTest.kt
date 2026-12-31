package com.kvrae.hisn.domain.waiting

import com.kvrae.hisn.domain.detection.BlurStrength
import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.detection.Strictness
import com.kvrae.hisn.domain.settings.Daylight
import com.kvrae.hisn.domain.settings.Language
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

    @Test fun whatWasChosenIsLockedWhileProtectionIsOn() {
        val changes = listOf<(Settings) -> Settings>(
            { it.copy(thorough = false) }, { it.copy(readText = false) }, { it.copy(blurPeople = false) },
            { it.copy(blurStrength = BlurStrength.LIGHT) }, { it.copy(blurStrength = BlurStrength.FULL) },
            { it.copy(blurWide = true) }, { it.copy(blurWhole = true) }, { it.copy(blurSmall = true) },
            { it.copy(blurTarget = BlurTarget.WOMEN) }, { it.copy(trustedApps = emptySet()) },
            { it.copy(trustedApps = setOf("bank", "other")) }, { it.copy(waitHours = 0) },
            { it.copy(waitHours = 72) }, { it.copy(prayersEndWait = true) },
            { it.copy(strongLock = false) },
        )
        for (settings in listOf(day, day.copy(strongLock = true))) for (change in changes) {
            if (change(settings) != settings) assertEquals(settings, settings.change(change = change))
            val off = settings.copy(enabled = false)
            assertEquals("at once while it is off", change(off), off.change(change = change))
        }
    }

    @Test fun layersCanBeAddedWhileProtectionIsOn() {
        val bare = day.copy(blurPeople = false, waitHours = 0)
        val additions = listOf<(Settings) -> Settings>(
            { it.copy(blurPeople = true, blurTarget = BlurTarget.WOMEN) },
            { it.copy(waitHours = 24, prayersEndWait = true) }, { it.copy(strongLock = true) },
        )
        for (add in additions) {
            val added = bare.change(change = add)
            assertEquals(add(bare), added)
            assertEquals("and stay", added, added.change { it.copy(blurPeople = false, waitHours = 0, strongLock = false) })
        }
    }

    @Test fun turningOffStillWaitsRightAfterAddingTheWait() {
        val added = day.copy(waitHours = 0).change { it.copy(waitHours = 24) }
        assertTrue(added.change { it.copy(enabled = false) }.enabled)
    }

    @Test fun theLevelChangesAtOnceWhileProtectionIsOn() {
        for (level in Strictness.entries) assertEquals(day.copy(strictness = level), day.change { it.copy(strictness = level) })
        val wish = day.copy(waiting = listOf(WaitingChange(Choice.STRICTNESS, "RELAXED", now + hour)))
        assertEquals(Strictness.STRICT, wish.change { it.copy(strictness = Strictness.STRICT) }.later(24).strictness)
    }

    @Test fun sitesCanBeAddedButNotRemovedWhileProtectionIsOn() {
        val own = day.copy(ownSites = setOf("a.com"))
        assertEquals(setOf("a.com", "b.com"), own.change { it.copy(ownSites = it.ownSites + "b.com") }.ownSites)
        assertEquals(setOf("a.com"), own.change { it.copy(ownSites = emptySet()) }.ownSites)
        assertEquals(emptySet<String>(), own.copy(enabled = false).change { it.copy(ownSites = emptySet()) }.ownSites)
    }

    @Test fun whatIsNoSettingStaysFree() {
        val changed = day.change { it.copy(language = Language.ENGLISH, daylight = Daylight.NIGHT, breakUntil = 5, confirmedSteps = setOf("A")) }
        assertEquals(day.copy(language = Language.ENGLISH, daylight = Daylight.NIGHT, breakUntil = 5, confirmedSteps = setOf("A")), changed)
    }

    @Test fun nothingElseChangesWhileTurningOff() {
        val asked = day.change { it.copy(enabled = false, thorough = false) }
        assertEquals(listOf(Choice.PROTECTION), asked.waiting.map { it.choice })
        assertEquals(day, asked.copy(waiting = emptyList()))
        assertEquals(day.copy(enabled = false), asked.later(24))
    }

    @Test fun theStrongLockEndsWithProtection() {
        val locked = day.copy(strongLock = true)
        assertTrue("not by itself", locked.change { it.copy(strongLock = false) }.strongLock)
        assertFalse(locked.copy(waitHours = 0).change { it.copy(enabled = false) }.strongLock)
        val asked = locked.change { it.copy(enabled = false) }
        assertTrue("still on while waiting", asked.strongLock)
        assertFalse(asked.later(24).strongLock)
    }

    @Test fun turningProtectionOnKeepsTheStrongLock() {
        val chosen = day.copy(enabled = false).change { it.copy(strongLock = true) }
        assertTrue(chosen.change { it.copy(enabled = true) }.strongLock)
    }

    @Test fun wishesOfAnOlderVersionStillHappen() {
        val wishes = listOf(
            WaitingChange(Choice.STRICTNESS, "RELAXED", now), WaitingChange(Choice.BLUR, "OFF", now),
            WaitingChange(Choice.THOROUGH, "", now), WaitingChange(Choice.TRUSTED_APP, "other", now),
            WaitingChange(Choice.TEXT, "", now), WaitingChange(Choice.SITES, "", now),
        )
        val done = day.copy(waiting = wishes).later(0)
        assertFalse(done.thorough || done.blurPeople)
        assertEquals(Strictness.RELAXED, done.strictness)
        assertEquals(setOf("bank", "other"), done.trustedApps)
        assertEquals(false, done.readText)
        assertTrue(done.waiting.isEmpty())
    }

    @Test fun choosingWhileOffForgetsOlderWishes() {
        val old = day.copy(enabled = false, waiting = listOf(WaitingChange(Choice.STRICTNESS, "RELAXED", now + hour)))
        assertTrue(old.change { it.copy(strictness = Strictness.STRICT) }.waiting.isEmpty())
    }

    @Test fun askingAgainKeepsTheFirstTime() {
        val twice = day.change { it.copy(enabled = false) }.change(now + hour) { it.copy(enabled = false) }
        assertEquals(now + 24 * hour, twice.waiting.single().readyAt)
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
        val wishes = ('a'..'f').map { WaitingChange(Choice.TRUSTED_APP, it.toString(), now) }
        assertEquals(WaitingTime.MAX_TRUSTED_APPS, day.copy(waiting = wishes).later(0).trustedApps.size)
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

    @Test fun theQuestionAboutReadingWordsCanBeAnswered() {
        for (answer in listOf(true, false)) {
            assertEquals(answer, day.copy(readText = null).change { it.copy(readText = answer) }.readText)
        }
    }
}
