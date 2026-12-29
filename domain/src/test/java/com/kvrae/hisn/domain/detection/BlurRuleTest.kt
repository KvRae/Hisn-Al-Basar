package com.kvrae.hisn.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlurRuleTest {
    private val area = Box(1f, 100f, 200f, 200f, 400f)
    private fun someone(woman: Float?, somebody: Float = 1f) = Person(area, woman, somebody)

    @Test fun peopleTooSmallToJudgeAreCoveredOnlyIfWanted() {
        for (target in listOf(BlurTarget.WOMEN, BlurTarget.MEN)) {
            assertFalse(BlurRule(target).includes(someone(null)))
            assertTrue(BlurRule(target, small = true).includes(someone(null)))
        }
    }

    @Test fun smallPeopleDontChangeWhoElseIsCovered() {
        val women = BlurRule(BlurTarget.WOMEN, small = true)
        assertTrue(women.includes(someone(0.9f)))
        assertFalse(women.includes(someone(0.1f)))
        assertFalse("nobody at all", women.includes(someone(null, somebody = 0.1f)))
    }

    @Test fun coversMoreAroundPeopleIfWanted() {
        assertEquals(area, BlurRule(BlurTarget.WOMEN).areaOf(someone(1f)))
        assertEquals(Box(1f, 85f, 185f, 215f, 415f), BlurRule(BlurTarget.WOMEN, wide = true).areaOf(someone(1f)))
    }

    @Test fun nothingIsBlurredLessThanTheLightestStrength() {
        assertTrue(BlurStrength.entries.all { it.cells <= 6 && it.veilDp >= 8 })
        assertEquals(BlurStrength.entries, BlurStrength.entries.sortedByDescending { it.cells })
    }
}
