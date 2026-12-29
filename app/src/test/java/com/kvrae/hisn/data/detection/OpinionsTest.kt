package com.kvrae.hisn.data.detection

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class OpinionsTest {
    private val steps = mutableListOf<String>()

    private fun judge(vararg opinions: Float) = runBlocking {
        worstOpinion(opinions.toList(), { it >= .5f }, { steps += "pause" }) { it.also { steps += "$it" } }
    }

    @Test fun judgesEverythingInSpiteOfPauses() {
        assertEquals(.3f, judge(.1f, .3f, .2f))
        assertEquals(listOf("0.1", "pause", "0.3", "pause", "0.2"), steps)
    }

    @Test fun neverPausesBeforeClosing() {
        assertEquals(.9f, judge(.9f, .1f))
        assertEquals(listOf("0.9"), steps)
    }

    @Test fun nothingSuspiciousNeedsNoOpinion() {
        assertEquals(0f, judge())
        assertEquals(emptyList<String>(), steps)
    }
}
