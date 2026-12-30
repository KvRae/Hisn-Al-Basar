package com.kvrae.hisn.domain.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnlockingTest {
    @Test fun appsFromAStoreNeedNoUnlocking() {
        for (cameBack in listOf(false, true)) assertNull(Unlocking.next(isFromFile = false, cameBack, sawAppInfo = false))
    }

    @Test fun leadsThroughTheRefusalStepByStep() {
        assertEquals(Unlocking.EXPECT_REFUSAL, Unlocking.next(true, cameBack = false, sawAppInfo = false))
        assertEquals(Unlocking.UNLOCK, Unlocking.next(true, cameBack = true, sawAppInfo = false))
        assertEquals(Unlocking.TRY_AGAIN, Unlocking.next(true, cameBack = true, sawAppInfo = true))
    }
}
