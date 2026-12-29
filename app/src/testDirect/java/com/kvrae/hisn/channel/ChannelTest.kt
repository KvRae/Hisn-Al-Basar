package com.kvrae.hisn.channel

import com.kvrae.hisn.domain.settings.Settings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test

class ChannelTest {
    @Test fun offersTheLockButDoesNotChooseIt() {
        assertNotNull(strongLock.firstChoice)
        assertFalse(strongLock.holds(Settings(consented = true, enabled = true)))
    }
}
