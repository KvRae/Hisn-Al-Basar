package com.kvrae.hisn.domain.setup

import com.kvrae.hisn.domain.settings.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class StrengthTest {
    private val steps = stepsFor(needsCapture = false, xiaomi = true)
    private val on = Settings(consented = true, enabled = true)

    private fun strength(settings: Settings = on, open: Set<SetupStep> = emptySet(), canBlur: Boolean = true, hasLock: Boolean = true) =
        Strength.of(settings, steps, canBlur, hasLock) { it in open }

    @Test fun oneSwitchIsEnoughToBegin() {
        val begun = strength(open = steps.toSet() - SetupStep.ACCESSIBILITY)
        assertEquals(1, begun.level)
        assertEquals(Stage.BEGINNING, begun.stage)
        assertEquals(Layer.WARNING, begun.next)
    }

    @Test fun nothingCountsWithoutTheFirstLayer() {
        val missing = strength(on.copy(blurPeople = true, waitHours = 24), setOf(SetupStep.ACCESSIBILITY))
        assertEquals(0, missing.level)
        assertEquals(Stage.NONE, missing.stage)
        assertEquals(Layer.SCREEN, missing.next)
        assertEquals(0, strength(on.copy(enabled = false)).level)
    }

    @Test fun everyLayerMakesStronger() {
        val shares = listOf(
            strength(open = setOf(SetupStep.BATTERY)), strength(), strength(on.copy(blurPeople = true)),
            strength(on.copy(blurPeople = true, waitHours = 1)),
            strength(on.copy(blurPeople = true, waitHours = 1, strongLock = true)),
        ).map { it.share }
        assertEquals(shares.sorted().distinct(), shares)
        assertEquals(1f, shares.last())
    }

    @Test fun onlyWhatThePhoneOffersCounts() {
        val full = strength(on.copy(waitHours = 24), canBlur = false, hasLock = false)
        assertFalse(Layer.PEOPLE in full.layers || Layer.LOCK in full.layers)
        assertNull(full.next)
        assertEquals(Stage.FULL, full.stage)
        val elsewhere = Strength.of(on, stepsFor(needsCapture = false, xiaomi = false), canBlur = true, hasLock = false) { false }
        assertFalse(Layer.START in elsewhere.layers)
    }
}
