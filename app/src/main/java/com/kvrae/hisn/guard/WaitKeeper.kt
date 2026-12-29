package com.kvrae.hisn.guard

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kvrae.hisn.capture.ScreenCaptureService
import com.kvrae.hisn.data.settings.SettingsStore
import com.kvrae.hisn.domain.waiting.Choice
import com.kvrae.hisn.domain.waiting.WaitingChange
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.sites.SiteBlocking
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Makes waiting changes happen when their time has come. Use on the main thread. */
object WaitKeeper {
    private const val CHECK_EVERY_MS = 60_000L

    /** Keeps watch while our process is alive; an alarm takes over when it isn't. */
    suspend fun run(context: Context) =
        SettingsStore.get(context).settings.map { it.waiting }.distinctUntilChanged().collectLatest {
            while (true) {
                val next = refresh(context) ?: break
                delay((next - System.currentTimeMillis()).coerceIn(1_000, CHECK_EVERY_MS))
            }
        }

    /** Does what is due and sets the alarm for the rest. Returns when the next change is due. */
    fun refresh(context: Context): Long? {
        val store = SettingsStore.get(context)
        val now = System.currentTimeMillis()
        val fixed = WaitingTime.fixClock(store.settings.value, now)
        if (fixed != store.settings.value) store.update { fixed }
        val due = WaitingTime.due(fixed, now)
        if (due.isNotEmpty()) apply(context, due)

        val next = store.settings.value.waiting.minOfOrNull { it.readyAt }
        val alarms = context.getSystemService(AlarmManager::class.java)
        val check = PendingIntent.getBroadcast(
            context, 0, Intent(context, WaitReceiver::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        if (next == null) alarms.cancel(check)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, check)
        return next
    }

    /** What the user wants. With a waiting time, this only starts the wait. Returns whether protection is off now. */
    fun turnOff(context: Context): Boolean {
        val store = SettingsStore.get(context)
        store.update { WaitingTime.guard(it, it.copy(enabled = false), System.currentTimeMillis()) }
        if (store.settings.value.enabled) return false
        ScreenCaptureService.stop(context)
        return true
    }

    /** The user ended the wait early. */
    fun applyAll(context: Context) = apply(context, SettingsStore.get(context).settings.value.waiting)

    private fun apply(context: Context, changes: List<WaitingChange>) {
        val store = SettingsStore.get(context)
        if (changes.any { it.choice == Choice.SITES }) SiteBlocking.disable(context)
        store.update { WaitingTime.apply(it, changes) }
        if (!store.settings.value.enabled) ScreenCaptureService.stop(context)
    }
}

/** Runs when a waiting change is due. */
class WaitReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WaitKeeper.refresh(context.applicationContext)
    }
}
