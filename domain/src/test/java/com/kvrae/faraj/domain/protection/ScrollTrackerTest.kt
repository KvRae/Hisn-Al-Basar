package com.kvrae.faraj.domain.protection

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollTrackerTest {
    private val tracker = ScrollTracker(settleMs = 200)

    @Test fun stillWithoutAnyScroll() = assertTrue(tracker.isStill(0))

    @Test fun movingUntilItSettles() {
        tracker.onScroll(1_000)
        assertFalse(tracker.isStill(1_199))
        assertTrue(tracker.isStill(1_200))
    }

    @Test fun olderFrameIsOutdatedByALaterScroll() {
        tracker.onScroll(1_000)
        tracker.onScroll(5_000)
        assertFalse(tracker.isStill(4_000))
    }
}
