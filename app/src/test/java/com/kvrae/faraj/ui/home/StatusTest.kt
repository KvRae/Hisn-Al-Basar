package com.kvrae.faraj.ui.home

import com.kvrae.faraj.domain.detection.EngineState
import com.kvrae.faraj.domain.settings.Settings
import com.kvrae.faraj.domain.setup.SetupStep
import com.kvrae.faraj.ui.dashboard.DashboardState
import org.junit.Assert.assertEquals
import org.junit.Test

/** The home screen must never call someone protected who isn't. */
class StatusTest {
    private fun status(
        enabled: Boolean = true, serviceOn: Boolean = true, breakUntil: Long = 0,
        engine: EngineState = EngineState.Loading, next: SetupStep? = null,
    ) = DashboardState(
        Settings(consented = true, enabled = enabled, breakUntil = breakUntil),
        serviceOn, capturing = false, engine = engine, now = 1_000
    ).status(next)

    @Test fun offWinsOverEverything() =
        assertEquals(Status.OFF, status(enabled = false, next = SetupStep.ACCESSIBILITY))

    @Test fun aMissingPermissionMeansNotProtected() =
        assertEquals(Status.SETUP_OPEN, status(serviceOn = false, next = SetupStep.ACCESSIBILITY))

    @Test fun aBreakIsNotProtection() =
        assertEquals(Status.ON_BREAK, status(serviceOn = false, breakUntil = 60_000))

    @Test fun withoutAModelNothingIsProtected() =
        assertEquals(Status.MODEL_MISSING, status(engine = EngineState.Failed("no model")))

    @Test fun aServiceThatIsStillConnectingDoesNotProtectYet() =
        assertEquals(Status.STARTING, status(serviceOn = false, engine = EngineState.Ready("GPU")))

    @Test fun loadingIsNotYetProtected() = assertEquals(Status.STARTING, status())

    @Test fun anOptionalStepDoesNotHideThatItWorks() = assertEquals(
        Status.PROTECTED, status(engine = EngineState.Ready("GPU"), next = SetupStep.BATTERY)
    )
}
