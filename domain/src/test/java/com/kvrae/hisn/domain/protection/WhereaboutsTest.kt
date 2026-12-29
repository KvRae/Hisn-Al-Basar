package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Region
import org.junit.Assert.assertEquals
import org.junit.Test

class WhereaboutsTest {
    private val stories = Row(Region(0, 300, 720, 800), page = Shift.NONE)
    private val story = Region(100, 400, 300, 700)
    private val post = Region(100, 900, 600, 1400)

    @Test fun onlyTheRowMovesSideways() {
        val now = Whereabouts(Shift.NONE, stories, Shift(-250, 0))
        assertEquals(Shift(-250, 0), now.wayOf(story, Whereabouts.START))
        assertEquals(Shift.NONE, now.wayOf(post, Whereabouts.START))
    }

    @Test fun theRowAlsoMovesWithThePage() {
        val now = Whereabouts(Shift(0, -100), stories, Shift(-250, 0))
        assertEquals(Shift(-250, -100), now.wayOf(story, Whereabouts.START))
        assertEquals(Shift(0, -100), now.wayOf(post, Whereabouts.START))
    }

    @Test fun findsTheRowAfterThePageMoved() {
        val seen = Whereabouts(Shift(0, -600), stories, Shift(-50, 0))
        val now = Whereabouts(Shift(0, -600), stories, Shift(-80, 0))
        assertEquals(Shift.NONE, now.wayOf(story, seen))
        assertEquals(Shift(-30, 0), now.wayOf(Region(100, -200, 300, 100), seen))
    }

    @Test fun anotherRowStartsFromNothing() {
        val other = Row(Region(0, 300, 720, 800), page = Shift.NONE)
        val seen = Whereabouts(Shift.NONE, other, Shift(-900, 0))
        assertEquals(Shift(-10, 0), Whereabouts(Shift.NONE, stories, Shift(-10, 0)).wayOf(story, seen))
    }
}
