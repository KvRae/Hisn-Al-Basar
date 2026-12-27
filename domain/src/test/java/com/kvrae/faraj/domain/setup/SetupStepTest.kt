package com.kvrae.faraj.domain.setup

import org.junit.Assert.assertEquals
import org.junit.Test

class SetupStepTest {
    @Test fun setupOnlyShowsStepsThePhoneNeeds() {
        assertEquals(
            listOf(SetupStep.ACCESSIBILITY, SetupStep.NOTIFICATIONS, SetupStep.AUTOSTART, SetupStep.BATTERY),
            stepsFor(needsCapture = false, xiaomi = true)
        )
        assertEquals(
            listOf(SetupStep.ACCESSIBILITY, SetupStep.SCREEN_CAPTURE, SetupStep.NOTIFICATIONS, SetupStep.BATTERY),
            stepsFor(needsCapture = true, xiaomi = false)
        )
    }
}
