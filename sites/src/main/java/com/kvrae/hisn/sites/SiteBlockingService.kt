package com.kvrae.hisn.sites

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat

/**
 * A VPN that only receives DNS lookups. All other traffic uses the normal connection directly, so
 * Hisn never sees page contents. Host names are not logged.
 *
 * During a banking break it instead takes in the traffic of every other app and drops it unread.
 */
class SiteBlockingService : VpnService() {
    private var tunnel: DnsTunnel? = null
    private var hold: ParcelFileDescriptor? = null
    private val mainThread = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        showNotification()
        return if (update()) START_STICKY else START_NOT_STICKY
    }

    /** Brings the connection in line with what is wanted now. Returns false if nothing is left to do. */
    private fun update(): Boolean {
        val app = SiteBlocking.heldFor(this)
        val filters = SiteBlocking.isEnabled(this)
        if (app != null) {
            if (app != SiteBlocking.onlineApp.value) hold(app)
            // Nothing gets through to other apps, so no site does either.
            SiteBlocking.mutableState.value =
                if (filters && hold != null) SiteBlockingState.ON else SiteBlockingState.OFF
        } else if (filters && tunnel == null) {
            // Opened before the old one closes, so that nothing slips through in between.
            tunnel = open()
            closeHold()
            if (tunnel != null) SiteBlocking.mutableState.value = SiteBlockingState.ON
        }
        val works = if (app != null) hold != null else filters && tunnel != null
        if (works) showNotification() else shutDown()
        return works
    }

    private fun hold(app: String) {
        val opened = openHold(app)
        closeHold()
        tunnel?.close()
        tunnel = null
        hold = opened
        SiteBlocking.mutableOnlineApp.value = app.takeIf { opened != null }
    }

    private fun closeHold() {
        hold?.close()
        hold = null
        SiteBlocking.mutableOnlineApp.value = null
    }

    /** Another VPN took over, or the user disconnected this one in Android's settings. */
    override fun onRevoke() = shutDownFromAnyThread()

    override fun onDestroy() {
        closeTunnel()
        if (instance === this) instance = null
        super.onDestroy()
    }

    /**
     * Android stays bound to a VPN service while its tunnel is open, so stopping the service is not
     * enough: [onDestroy] would never run and the filter would stay on. Main thread only.
     */
    private fun shutDown() {
        closeTunnel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun shutDownFromAnyThread() {
        mainThread.post(::shutDown)
    }

    private fun closeTunnel() {
        tunnel?.close()
        tunnel = null
        closeHold()
        SiteBlocking.mutableState.value = SiteBlockingState.OFF
    }

    private fun builder(): Builder = Builder()
        .setSession(applicationContext.getString(R.string.sites_name))
        .addAddress("10.111.222.1", 32)
        .addAddress("fd66:6172:616a::1", 128)
        .addDnsServer(DNS_ADDRESS)
        .addRoute(DNS_ADDRESS, 32)
        .setMtu(DnsTunnel.MTU)
        .setBlocking(false)
        // Our own lookups must not loop back into the tunnel.
        .addDisallowedApplication(packageName)

    /** Everything is routed here except for [app]. Nobody reads it, so Android drops it. */
    private fun openHold(app: String): ParcelFileDescriptor? = try {
        val builder = builder().addRoute("0.0.0.0", 0).addRoute("::", 0).addDisallowedApplication(app)
        try {
            // Bank apps ask Google's services whether the phone is safe.
            builder.addDisallowedApplication(PLAY_SERVICES)
        } catch (_: PackageManager.NameNotFoundException) {
            // A phone without them.
        }
        builder.establish()
    } catch (e: PackageManager.NameNotFoundException) {
        Log.e(TAG, "The app is gone", e)
        null
    } catch (e: IllegalStateException) {
        Log.e(TAG, "Could not start", e)
        null
    } catch (e: SecurityException) {
        Log.e(TAG, "Could not start", e)
        null
    }

    private fun open(): DnsTunnel? = try {
        val builder = builder()
        // Apps that ignore the system's DNS server are filtered (IPv4) or cut off (the rest).
        PUBLIC_DNS_V4.forEach { builder.addRoute(it, 32) }
        PUBLIC_DNS_V6.forEach { builder.addRoute(it, 128) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) builder.setMetered(false)
        packageManager.getLaunchIntentForPackage(packageName)?.let {
            builder.setConfigureIntent(PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE))
        }
        builder.establish()?.let {
            DnsTunnel(this, it, ::showReachability, onFailure = ::shutDownFromAnyThread).apply { start() }
        }
    } catch (e: IllegalStateException) {
        Log.e(TAG, "Could not start", e)
        null
    } catch (e: SecurityException) {
        Log.e(TAG, "Could not start", e)
        null
    }

    private fun showReachability(unreachable: Boolean) {
        SiteBlocking.mutableState.value =
            if (unreachable) SiteBlockingState.UNREACHABLE else SiteBlockingState.ON
    }

    private fun showNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL, applicationContext.getString(R.string.sites_channel), NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_sites_shield)
            .setContentTitle(applicationContext.getString(
                if (hold != null) R.string.hold_notification else R.string.sites_notification
            ))
            .setOngoing(true)
        packageManager.getLaunchIntentForPackage(packageName)?.let {
            notification.setContentIntent(
                PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
            )
        }
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
        } else 0
        ServiceCompat.startForeground(this, 2, notification.build(), type)
    }

    companion object {
        private const val TAG = "HisnSites"
        private const val CHANNEL = "sites"
        private const val DNS_ADDRESS = "10.111.222.2"

        private const val PLAY_SERVICES = "com.google.android.gms"

        private var instance: SiteBlockingService? = null

        internal val isRunning get() = instance?.let { it.tunnel != null || it.hold != null } == true

        /** Follows a change of what is wanted, and ends the service if nothing is. Main thread only. */
        internal fun refresh() {
            instance?.update()
        }

        private val PUBLIC_DNS_V4 = listOf(
            "8.8.8.8", "8.8.4.4", "1.1.1.1", "1.0.0.1", "9.9.9.9", "149.112.112.112",
            "208.67.222.222", "208.67.220.220", "94.140.14.14", "94.140.15.15",
        )
        private val PUBLIC_DNS_V6 = listOf(
            "2001:4860:4860::8888", "2001:4860:4860::8844", "2606:4700:4700::1111",
            "2606:4700:4700::1001", "2620:fe::fe", "2620:fe::9",
        )
    }
}
