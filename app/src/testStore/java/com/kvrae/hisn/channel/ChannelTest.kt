package com.kvrae.hisn.channel

import com.kvrae.hisn.domain.settings.Settings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** The stores forbid getting in the way of uninstalling. */
class ChannelTest {
    @Test fun nothingOffersOrHoldsALock() {
        assertNull(strongLock.firstChoice)
        assertFalse(strongLock.holds(Settings(consented = true, enabled = true, strongLock = true)))
    }
}
