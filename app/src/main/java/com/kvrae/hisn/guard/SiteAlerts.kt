package com.kvrae.hisn.guard

import android.app.PendingIntent
import android.content.Context
import com.kvrae.hisn.R
import com.kvrae.hisn.sites.SiteBlocking
import com.kvrae.hisn.sites.SiteBlockingState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine

/** Tells the user when another VPN has replaced site blocking, which otherwise nobody would notice. */
object SiteAlerts {
    private const val NOTIFICATION_ID = 4

    /** Starting takes a moment, also after a restart. */
    private const val PATIENCE_MS = 5_000L

    /** Watches until cancelled. */
    suspend fun run(context: Context) =
        combine(SiteBlocking.state, SiteBlocking.onlineApp, SiteBlocking.wishes) { state, online, _ -> state to online }
            .collectLatest { (state, online) ->
                val held = SiteBlocking.heldFor(context)
                val isStopped = if (held != null) online != held
                else SiteBlocking.isEnabled(context) && state == SiteBlockingState.OFF
                if (!isStopped) return@collectLatest ProtectionAlerts.cancel(context, NOTIFICATION_ID)
                delay(PATIENCE_MS)
                show(context, if (held != null) R.string.hold_stopped else R.string.sites_stopped)
            }

    private fun show(context: Context, text: Int) {
        val app = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val open = PendingIntent.getActivity(context, 4, app, PendingIntent.FLAG_IMMUTABLE)
        ProtectionAlerts.warn(context, NOTIFICATION_ID, context.getString(R.string.sites_stopped_title), context.getString(text), open)
    }
}
