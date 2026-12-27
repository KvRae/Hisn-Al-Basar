package com.kvrae.faraj

import com.kvrae.faraj.setup.SetupStep
import com.kvrae.faraj.setup.stepsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionTest {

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
