package com.kvrae.hisn.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrictnessTest {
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

    @Test fun quickModelOnlyPicksWhatToLookAt() {
        assertTrue(scores(porn = .6f).isSuspicious)
        assertTrue(scores(hentai = .6f).isSuspicious)
        assertTrue(scores(sexy = .6f).isSuspicious)
        assertTrue(scores(porn = .3f, sexy = .3f).isSuspicious)
        assertFalse(scores(porn = .1f, sexy = .1f).isSuspicious)
    }

    @Test fun allLevelsBlockClearCasesAndAllowDoubtfulOnes() = Strictness.entries.forEach {
        assertTrue(it.blocks(.93f))
        assertFalse(it.blocks(.5f))
        assertFalse(it.blocks(0f))
    }

    @Test fun strictnessChangesResult() {
        assertTrue(Strictness.STRICT.blocks(.75f))
        assertFalse(Strictness.BALANCED.blocks(.75f))
        assertTrue(Strictness.BALANCED.blocks(.82f))
        assertFalse(Strictness.RELAXED.blocks(.82f))
    }

    @Test fun onlyClearDetectionsAreCertain() {
        assertTrue(Strictness.isCertain(.93f))
        assertFalse(Strictness.isCertain(.75f))
    }
}
