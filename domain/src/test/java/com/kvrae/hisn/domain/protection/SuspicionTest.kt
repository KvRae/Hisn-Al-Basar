package com.kvrae.hisn.domain.protection

import com.kvrae.hisn.domain.detection.Strictness
import com.kvrae.hisn.domain.protection.Verdict.ALLOW
import com.kvrae.hisn.domain.protection.Verdict.CLOSE
import com.kvrae.hisn.domain.protection.Verdict.LOOK_AGAIN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuspicionTest {
    private val suspicion = Suspicion(memoryMs = 10_000)

    private fun look(opinion: Float, at: Long, app: String = "a") =
        suspicion.judge(app, opinion, Strictness.STRICT, at)

    @Test fun oneCertainLookCloses() = assertEquals(CLOSE, look(.95f, 0))

    @Test fun aStillPictureClosesAtTheSecondLook() {
        assertEquals(LOOK_AGAIN, look(.75f, 0))
        assertEquals(CLOSE, look(.75f, 500))
    }

    @Test fun aLowerFrameInAVideoDoesNotStartOver() {
        assertEquals(LOOK_AGAIN, look(.75f, 0))
        assertEquals(LOOK_AGAIN, look(.6f, 500))
        assertEquals(ALLOW, look(.1f, 1_000))
        assertEquals(CLOSE, look(.78f, 1_500))
    }

    @Test fun oneHitIsForgottenAfterAWhile() {
        look(.75f, 0)
        assertEquals(LOOK_AGAIN, look(.75f, 10_001))
    }

    @Test fun worryingLooksAloneNeverClose() {
        for (i in 0..20L) assertEquals(LOOK_AGAIN, look(.65f, i * 500))
        assertTrue(suspicion.isUrgent)
        assertEquals(ALLOW, look(.2f, 11_000))
        assertFalse(suspicion.isUrgent)
    }

    @Test fun theAppIsHiddenFromTheFirstDoubtUntilItLooksSafe() {
        look(.65f, 0)
        assertTrue(suspicion.mustHide(0))
        look(.75f, 500)
        assertTrue(suspicion.mustHide(500))
        look(.6f, 1_000)
        assertTrue(suspicion.mustHide(1_000))
        look(.1f, 1_500)
        assertFalse(suspicion.mustHide(1_500))
    }

    @Test fun aDoubtfulPageIsHiddenOnlyForAMoment() {
        look(.65f, 0)
        look(.65f, 2_000)
        assertTrue(suspicion.mustHide(2_900))
        look(.65f, 3_000)
        assertFalse(suspicion.mustHide(3_000))
    }

    @Test fun afterASafeLookANewDoubtHidesAgain() {
        look(.65f, 0)
        look(.1f, 1_000)
        assertFalse(suspicion.mustHide(1_000))
        look(.65f, 5_000)
        assertTrue(suspicion.mustHide(5_000))
    }

    @Test fun aPausedVideoIsNotHiddenForever() {
        look(.75f, 0)
        look(.6f, 500)
        assertFalse(suspicion.mustHide(10_001))
    }

    @Test fun anotherAppStartsFresh() {
        look(.75f, 0)
        assertEquals(LOOK_AGAIN, look(.75f, 500, app = "b"))
        assertEquals(LOOK_AGAIN, look(.75f, 1_000))
    }

    @Test fun closingStartsFresh() {
        look(.95f, 0)
        assertEquals(LOOK_AGAIN, look(.75f, 500))
    }

    @Test fun aLabelHidesTheAppUntilTwoSafeLooks() {
        assertTrue(suspicion.onRead("a", true, 0))
        assertTrue(suspicion.mustHide(0))
        assertEquals(LOOK_AGAIN, look(.1f, 500))
        assertEquals(ALLOW, look(.1f, 1_000))
        assertFalse(suspicion.mustHide(1_000))
        // The same label is still there: the page was checked and stays visible.
        assertFalse(suspicion.onRead("a", true, 1_500))
        assertFalse(suspicion.mustHide(1_500))
    }

    @Test fun aLabelledPageThatStaysTheSameIsShownAgain() {
        suspicion.onRead("a", true, 0)
        repeat(2) { suspicion.sawNothingNew() }
        assertFalse(suspicion.isUrgent)
    }

    @Test fun nextToALabelOneHitIsEnough() {
        suspicion.onRead("a", true, 0)
        assertEquals(CLOSE, look(.75f, 500))
    }

    @Test fun withoutTheLabelTwoHitsAreNeededAgain() {
        suspicion.onRead("a", true, 0)
        suspicion.onRead("a", false, 1_000)
        assertEquals(LOOK_AGAIN, look(.75f, 1_500))
    }

    @Test fun aDoubtfulLabelledPageIsNotHiddenForever() {
        suspicion.onRead("a", true, 0)
        look(.6f, 5_000)
        assertTrue(suspicion.mustHide(5_000))
        look(.6f, 10_001)
        assertFalse(suspicion.mustHide(10_001))
    }
}
