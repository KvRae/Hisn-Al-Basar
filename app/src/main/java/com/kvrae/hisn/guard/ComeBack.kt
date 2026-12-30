package com.kvrae.hisn.guard

import android.content.Context
import com.kvrae.hisn.capture.ProtectionService
import com.kvrae.hisn.channel.selfRestart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Brings screen checking back after a banking break, if the user has allowed that. Use on the main thread. */
object ComeBack {
    private const val TRIES = 2

    /** Android needs a moment to start the service, more on a slow phone. */
    private const val START_MS = 10_000L

    /** Android has to notice that it is off before it can be switched on again. */
    private const val PAUSE_MS = 1_000L

    private val scope: CoroutineScope = MainScope()
    private var job: Job? = null

    val isTrying get() = job?.isActive == true

    /** The last try didn't work, so the user has to do it. */
    var hasFailed = false
        private set

    fun isPossible(context: Context) = !hasFailed && selfRestart.isAllowed(context)

    /** Returns false if only the user can do it. With [again], an earlier failure doesn't count. */
    fun start(context: Context, again: Boolean = false): Boolean {
        if (isTrying) return true
        if (again) hasFailed = false
        if (!isPossible(context)) return false
        val app = context.applicationContext
        job = scope.launch {
            hasFailed = !bringBack(app)
            job = null
            ProtectionAlerts.refresh(app)
        }
        return true
    }

    private suspend fun bringBack(context: Context): Boolean {
        repeat(TRIES) {
            // Android may still list a service that it doesn't run. Only a change starts it.
            if (!ProtectionService.connected.value && ProtectionAlerts.isServiceOn(context)) {
                selfRestart.switchOff(context)
                delay(PAUSE_MS)
            }
            if (!selfRestart.switchOn(context)) return false
            if (withTimeoutOrNull(START_MS) { ProtectionService.connected.first { it } } != null) return true
        }
        // Otherwise it would look as if it were on.
        selfRestart.switchOff(context)
        return false
    }
}
