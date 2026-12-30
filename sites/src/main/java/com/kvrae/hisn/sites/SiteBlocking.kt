package com.kvrae.hisn.sites

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SiteBlockingState { OFF, ON, UNREACHABLE }

/** The module's only public entry point, so the feature can be removed easily. */
object SiteBlocking {
    internal val mutableState = MutableStateFlow(SiteBlockingState.OFF)
    val state: StateFlow<SiteBlockingState> = mutableState.asStateFlow()

    internal val mutableOnlineApp = MutableStateFlow<String?>(null)

    /** The one app that is online while [holdOthers] really keeps the others offline, or null. */
    val onlineApp: StateFlow<String?> = mutableOnlineApp.asStateFlow()

    private val mutableWishes = MutableStateFlow(0)

    /** Changes whenever [isEnabled] or [heldFor] may have. */
    val wishes: StateFlow<Int> = mutableWishes.asStateFlow()

    /** Knows adult sites by their host name, also while site blocking is off. Loads the list when first asked. */
    fun adultSites(context: Context): (String) -> Boolean {
        val list by lazy { BlockList.read(context.applicationContext.assets.open("blocklist.bin")) }
        return { host -> list.blocks(host) }
    }

    /** Android's own VPN question, or null if the user already allowed it. */
    fun permissionIntent(context: Context): Intent? = VpnService.prepare(context)

    /** What the user chose, which survives restarts. [state] says whether it is really running. */
    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean("enabled", false)

    /** Needs [permissionIntent] to be null. */
    fun enable(context: Context) {
        wish(context) { putBoolean("enabled", true) }
        start(context)
    }

    fun disable(context: Context) {
        wish(context) { putBoolean("enabled", false) }
        SiteBlockingService.refresh()
    }

    /**
     * Takes every app offline except [app], until [release]. Survives restarts. Needs
     * [permissionIntent] to be null; [onlineApp] says when it works.
     */
    fun holdOthers(context: Context, app: String) {
        wish(context) { putString("online_app", app) }
        start(context)
    }

    /** All apps are online again, and sites are blocked as before. Main thread only. */
    fun release(context: Context) {
        if (heldFor(context) == null) return
        wish(context) { remove("online_app") }
        // If taking the others offline failed, the service has ended and with it site blocking.
        if (SiteBlockingService.isRunning) SiteBlockingService.refresh() else resume(context)
    }

    /** What was asked for with [holdOthers], whether or not it is running. */
    fun heldFor(context: Context): String? = prefs(context).getString("online_app", null)

    /** A Private DNS server chosen in Android's settings bypasses the filter completely. */
    fun isBypassedByPrivateDns(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val manager = context.getSystemService(ConnectivityManager::class.java)
        return manager.getLinkProperties(manager.activeNetwork)?.privateDnsServerName != null
    }

    /** Restarts whatever the user wants here but the system ended it, e.g. a phone cleaner. */
    fun resume(context: Context) {
        val wanted = isEnabled(context) || heldFor(context) != null
        if (SiteBlockingService.isRunning || !wanted || permissionIntent(context) != null) return
        try {
            start(context)
        } catch (e: IllegalStateException) {
            // Android may refuse a start from the background. The app then offers to turn it on.
            Log.w("HisnSites", "Could not resume site blocking", e)
        }
    }

    private fun start(context: Context) = ContextCompat.startForegroundService(
        context, Intent(context, SiteBlockingService::class.java)
    )

    private fun wish(context: Context, change: SharedPreferences.Editor.() -> Unit) {
        prefs(context).edit(action = change)
        mutableWishes.update { it + 1 }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences("site_blocking", Context.MODE_PRIVATE)
}
