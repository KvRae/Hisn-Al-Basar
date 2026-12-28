package com.kvrae.faraj.domain.detection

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

    @Test fun blocksUnsafeAndAllowsNeutral() = Strictness.entries.forEach {
        assertTrue(it.blocks(scores(porn = .97f)))
        assertTrue(it.blocks(scores(hentai = .97f)))
        assertTrue(it.blocks(scores(sexy = .97f)))
        assertFalse(it.blocks(scores(porn = .1f, sexy = .1f)))
    }

    @Test fun onlyClearDetectionsAreCertain() {
        assertTrue(Strictness.isCertain(scores(porn = .9f)))
        assertFalse(Strictness.isCertain(scores(hentai = .55f)))
    }

    @Test fun strictnessChangesResult() {
        assertTrue(Strictness.STRICT.blocks(scores(sexy = .6f)))
        assertFalse(Strictness.BALANCED.blocks(scores(sexy = .6f)))
    }

    @Test fun blocksWhenSplitBetweenPornAndSexy() =
        assertTrue(Strictness.STRICT.blocks(scores(porn = .4f, sexy = .4f)))
}
