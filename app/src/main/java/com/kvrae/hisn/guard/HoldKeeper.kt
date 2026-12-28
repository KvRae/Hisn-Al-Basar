package com.kvrae.hisn.guard

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kvrae.hisn.sites.SiteBlocking

/**
 * Keeps the other apps offline for a banking break even if a phone cleaner ends Hisn. Android doesn't
 * restart a VPN service whose process died, and the accessibility service that would is off then.
 */
object HoldKeeper {
    private const val CHECK_EVERY_MS = 30_000L

    fun refresh(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val check = PendingIntent.getBroadcast(
            context, 0, Intent(context, HoldReceiver::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        if (SiteBlocking.heldFor(context) == null) return alarms.cancel(check)
        SiteBlocking.resume(context)
        // Doesn't wake the phone: nobody can use other apps while it sleeps.
        alarms.set(AlarmManager.RTC, System.currentTimeMillis() + CHECK_EVERY_MS, check)
    }
}

class HoldReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = HoldKeeper.refresh(context.applicationContext)
}
