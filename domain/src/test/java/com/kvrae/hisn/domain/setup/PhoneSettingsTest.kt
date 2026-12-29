package com.kvrae.hisn.domain.setup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneSettingsTest {
    private val phone = PhoneSettings(accessibility = true, notifications = true, autostart = null, battery = true)
    private val confirmed = setOf("AUTOSTART", "BATTERY")

    @Test fun thePhoneKnowsBetterThanTheUserRemembers() {
        assertFalse(phone.copy(autostart = false).startsWithPhone(confirmed))
        assertTrue(phone.copy(autostart = true).startsWithPhone(emptySet()))
    }

    @Test fun theUsersWordCountsIfThePhoneDoesntTell() {
        assertTrue(phone.startsWithPhone(confirmed))
        assertFalse(phone.startsWithPhone(emptySet()))
    }

    @Test fun asksTheUserOnlyWhatThePhoneDoesntTell() {
        assertTrue(phone.needsWord(SetupStep.AUTOSTART))
        assertFalse(phone.copy(autostart = false).needsWord(SetupStep.AUTOSTART))
        assertFalse(phone.needsWord(SetupStep.BATTERY))
    }
}
