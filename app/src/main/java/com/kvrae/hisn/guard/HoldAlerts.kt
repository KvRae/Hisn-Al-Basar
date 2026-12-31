package com.kvrae.hisn.guard

import android.app.PendingIntent
import android.content.Context
import com.kvrae.hisn.R
import com.kvrae.hisn.hold.Hold
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine

/** Tells the user when another VPN has ended a banking break's hold on the other apps, which otherwise nobody would notice. */
object HoldAlerts {
    private const val NOTIFICATION_ID = 4

    /** Starting takes a moment, also after a restart. */
    private const val PATIENCE_MS = 5_000L

    /** Watches until cancelled. */
    suspend fun run(context: Context) =
        combine(Hold.onlineApp, Hold.wishes) { online, _ -> online }.collectLatest { online ->
            val held = Hold.appOf(context)
            if (held == null || online == held) return@collectLatest ProtectionAlerts.cancel(context, NOTIFICATION_ID)
            delay(PATIENCE_MS)
            val app = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return@collectLatest
            val open = PendingIntent.getActivity(context, 4, app, PendingIntent.FLAG_IMMUTABLE)
            ProtectionAlerts.warn(
                context, NOTIFICATION_ID, context.getString(R.string.hold_stopped_title), context.getString(R.string.hold_stopped), open
            )
        }
}
