package com.kvrae.hisn.hold

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.VpnService
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Takes every app but one offline during a banking break. Hisn itself has no internet permission, and needs none for it. */
object Hold {
    internal val mutableOnlineApp = MutableStateFlow<String?>(null)

    /** The one app that is online while the others are really kept offline, or null. */
    val onlineApp: StateFlow<String?> = mutableOnlineApp.asStateFlow()

    private val mutableWishes = MutableStateFlow(0)

    /** Changes whenever [appOf] may have. */
    val wishes: StateFlow<Int> = mutableWishes.asStateFlow()

    /** Android's own VPN question, or null if the user already allowed it. Only ask when about to [start]: it can end another VPN. */
    fun permissionIntent(context: Context): Intent? = VpnService.prepare(context)

    /** Needs [permissionIntent] to be null. Survives restarts; [onlineApp] says when it works. */
    fun start(context: Context, app: String) {
        wish(context) { putString(APP, app) }
        run(context)
    }

    /** All apps are online again. Main thread only. */
    fun release(context: Context) {
        if (appOf(context) == null) return
        wish(context) { remove(APP) }
        HoldService.refresh()
    }

    /** What was asked for with [start], whether or not it is running. */
    fun appOf(context: Context): String? = prefs(context).getString(APP, null)

    /** Restarts it if the system ended it, e.g. a phone cleaner. */
    fun resume(context: Context) {
        if (appOf(context) == null || HoldService.isRunning || permissionIntent(context) != null) return
        try {
            run(context)
        } catch (e: IllegalStateException) {
            // Android may refuse a start from the background.
            Log.w("HisnHold", "Could not resume", e)
        }
    }

    private fun run(context: Context) =
        ContextCompat.startForegroundService(context, Intent(context, HoldService::class.java))

    private fun wish(context: Context, change: SharedPreferences.Editor.() -> Unit) {
        prefs(context).edit(action = change)
        mutableWishes.update { it + 1 }
    }

    private fun prefs(context: Context) = context.getSharedPreferences("hold", Context.MODE_PRIVATE)

    private const val APP = "online_app"
}
