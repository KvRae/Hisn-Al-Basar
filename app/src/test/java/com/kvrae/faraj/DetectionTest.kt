package com.kvrae.faraj

import com.kvrae.faraj.blocking.StrikeTracker
import com.kvrae.faraj.detection.Region
import com.kvrae.faraj.detection.Scores
import com.kvrae.faraj.detection.Strictness
import com.kvrae.faraj.detection.scanRegions
import com.kvrae.faraj.setup.SetupStep
import com.kvrae.faraj.setup.stepsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionTest {
    private fun scores(porn: Float = 0f, sexy: Float = 0f, hentai: Float = 0f) =
        Scores(0f, hentai, 1f - porn - sexy - hentai, porn, sexy)

    @Test fun outputOrderMatchesModelLabels() {
        val s = Scores.from(floatArrayOf(.1f, .2f, .3f, .15f, .25f))
        assertEquals(.1f, s.drawings)
        assertEquals(.2f, s.hentai)
        assertEquals(.3f, s.neutral)
        assertEquals(.15f, s.porn)
        assertEquals(.25f, s.sexy)
    }

    @Test fun blocksUnsafeAndAllowsNeutral() = Strictness.entries.forEach {
        assertTrue(it.blocks(scores(porn = .97f)))
        assertTrue(it.blocks(scores(hentai = .97f)))
        assertTrue(it.blocks(scores(sexy = .97f)))
        assertFalse(it.blocks(scores(porn = .1f, sexy = .1f)))
    }

    @Test fun strictnessChangesResult() {
        assertTrue(Strictness.STRICT.blocks(scores(sexy = .6f)))
        assertFalse(Strictness.BALANCED.blocks(scores(sexy = .6f)))
    }

    @Test fun blocksWhenSplitBetweenPornAndSexy() =
        assertTrue(Strictness.STRICT.blocks(scores(porn = .4f, sexy = .4f)))

    @Test fun regionsCoverWholeScreen() {
        for ((w, h) in listOf(1080 to 2400, 2400 to 1080, 540 to 541, 500 to 500, 1 to 3)) {
            for (thorough in listOf(false, true)) {
                val regions = scanRegions(w, h, thorough)
                assertEquals(Region(0, 0, w, h), regions.first())
                assertTrue(regions.all { it.left >= 0 && it.top >= 0 && it.right <= w && it.bottom <= h })
                val tiles = regions.drop(1)
                if (tiles.isEmpty()) continue
                for (x in 0 until w step 7) for (y in 0 until h step 7) assertTrue(
                    "$w x $h misses $x,$y",
                    tiles.any { x in it.left until it.right && y in it.top until it.bottom }
                )
            }
        }
        assertEquals(4, scanRegions(1080, 2400, false).size)
        assertEquals(14, scanRegions(1080, 2400, true).size)
    }

    @Test fun locksAfterThreeStrikesThenUnlocks() {
        val t = StrikeTracker(maxStrikes = 3, windowMs = 100, shortLockMs = 5, longLockMs = 50)
        t.record("a", 0)
        assertTrue(t.isLocked("a", 4))
        assertFalse(t.isLocked("a", 5))
        t.record("a", 10)
        assertFalse(t.isLocked("a", 16))
        t.record("a", 20)
        assertTrue(t.isLocked("a", 69))
        assertFalse(t.isLocked("b", 21))
        assertFalse(t.isLocked("a", 70))
    }

    @Test fun setupOnlyShowsStepsThePhoneNeeds() {
        assertEquals(
            listOf(SetupStep.ACCESSIBILITY, SetupStep.NOTIFICATIONS, SetupStep.AUTOSTART, SetupStep.BATTERY),
            stepsFor(needsCapture = false, xiaomi = true)
        )
        assertEquals(
            listOf(SetupStep.ACCESSIBILITY, SetupStep.SCREEN_CAPTURE, SetupStep.NOTIFICATIONS, SetupStep.BATTERY),
            stepsFor(needsCapture = true, xiaomi = false)
        )
    }

    @Test fun oldStrikesExpire() {
        val t = StrikeTracker(maxStrikes = 2, windowMs = 100, shortLockMs = 5, longLockMs = 50)
        t.record("a", 0); t.record("a", 100)
        assertFalse(t.isLocked("a", 106))
    }
}
