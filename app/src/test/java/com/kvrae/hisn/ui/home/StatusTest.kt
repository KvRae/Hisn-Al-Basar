package com.kvrae.hisn.ui.home

import com.kvrae.hisn.R
import com.kvrae.hisn.domain.detection.EngineState
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.setup.SetupStep
import com.kvrae.hisn.ui.dashboard.DashboardState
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

    /** The strong lock goes back from the app info, so nobody may be sent there. */
    @Test fun aMissingModelLeadsToAPageThatStaysOpen() {
        assertEquals(R.string.app_info, Status.MODEL_MISSING.fix(holds = false))
        assertEquals(R.string.leave_shortcut, Status.MODEL_MISSING.fix(holds = true))
    }

    @Test fun theLockChangesNoOtherAdvice() {
        for (status in Status.entries - Status.MODEL_MISSING) assertEquals(status.fix(false), status.fix(true))
    }

    @Test fun aServiceThatIsStillConnectingDoesNotProtectYet() =
        assertEquals(Status.STARTING, status(serviceOn = false, engine = EngineState.Ready))

    @Test fun loadingIsNotYetProtected() = assertEquals(Status.STARTING, status())

    @Test fun anOptionalStepDoesNotHideThatItWorks() = assertEquals(
        Status.PROTECTED, status(engine = EngineState.Ready, next = SetupStep.BATTERY)
    )
}
