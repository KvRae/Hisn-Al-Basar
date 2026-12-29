package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageMotionTest {
    @Test fun followsAThingOnThePage() =
        assertEquals(Shift(0, -120), Shift.between(Region(0, 500, 720, 900), Region(0, 380, 720, 780)))

    @Test fun followsAThingThatIsPartlyOffTheScreen() {
        assertEquals(Shift(0, -300), Shift.between(Region(0, 100, 720, 900), Region(0, 48, 720, 600)))
        assertEquals(Shift(0, 300), Shift.between(Region(0, 1000, 720, 1600), Region(0, 1300, 720, 1600)))
    }

    @Test fun knowsWhereThePageIsGoing() {
        val motion = PageMotion()
        assertEquals(Shift.NONE, motion.ahead(50))
        motion.record(0, Shift(0, 0))
        motion.record(100, Shift(0, -200))
        assertEquals(Shift(0, -100), motion.ahead(50))
        motion.record(200, Shift(0, -200))
        assertEquals(Shift.NONE, motion.ahead(50))
    }

    @Test fun goesOnAtTheSameSpeedForAMoment() {
        val motion = PageMotion()
        assertEquals(Shift.NONE, motion.expectedAt(50))
        motion.record(0, Shift(0, 0))
        motion.record(100, Shift(0, -200))
        assertEquals(Shift(0, -300), motion.expectedAt(150))
        assertEquals(Shift(0, -200), motion.expectedAt(5_000))
    }

    @Test fun remembersWhereThePageWas() {
        val motion = PageMotion()
        assertEquals(Shift.NONE, motion.at(5))
        motion.record(10, Shift(0, 0))
        motion.record(20, Shift(0, -50))
        motion.record(30, Shift(0, -90))
        assertEquals(Shift(0, 0), motion.at(5))
        assertEquals(Shift(0, -50), motion.at(29))
        assertEquals(Shift(0, -90), motion.now)
    }

    @Test fun noticesThatAListReusedAThing() {
        val motion = PageMotion()
        assertFalse(motion.isLeapBack(Shift(0, 900), 400))
        motion.record(0, Shift(0, 0))
        motion.record(100, Shift(0, -200))
        assertTrue(motion.isLeapBack(Shift(0, 900), 400))
        // The user may turn around, and may also fling the page.
        assertFalse(motion.isLeapBack(Shift(0, -100), 400))
        assertFalse(motion.isLeapBack(Shift(0, -1_200), 400))
    }
}
