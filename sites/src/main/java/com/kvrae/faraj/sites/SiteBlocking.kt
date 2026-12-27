package com.kvrae.faraj.sites

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SiteBlockingState { OFF, ON, UNREACHABLE }

/** The module's only public entry point, so the feature can be removed easily. */
object SiteBlocking {
    internal val mutableState = MutableStateFlow(SiteBlockingState.OFF)
    val state: StateFlow<SiteBlockingState> = mutableState.asStateFlow()

    /** Android's own VPN question, or null if the user already allowed it. */
    fun permissionIntent(context: Context): Intent? = VpnService.prepare(context)

    /** What the user chose, which survives restarts. [state] says whether it is really running. */
    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean("enabled", false)

    /** Needs [permissionIntent] to be null. */
    fun enable(context: Context) {
        prefs(context).edit { putBoolean("enabled", true) }
        start(context)
    }

    fun disable(context: Context) {
        prefs(context).edit { putBoolean("enabled", false) }
        context.stopService(Intent(context, SiteBlockingService::class.java))
    }

    /** A Private DNS server chosen in Android's settings bypasses the filter completely. */
    fun isBypassedByPrivateDns(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val manager = context.getSystemService(ConnectivityManager::class.java)
        return manager.getLinkProperties(manager.activeNetwork)?.privateDnsServerName != null
    }

    internal fun start(context: Context) = ContextCompat.startForegroundService(
        context, Intent(context, SiteBlockingService::class.java)
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences("site_blocking", Context.MODE_PRIVATE)
}
