package com.kvrae.hisn.hold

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
import com.kvrae.hisn.R

/**
 * A VPN that leads nowhere: it takes in the traffic of every app but one, and Android drops it unread. Hisn could not
 * pass anything on, because it has no internet permission.
 */
class HoldService : VpnService() {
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
        val app = Hold.appOf(this)
        if (app != null && app != Hold.onlineApp.value) {
            // Opened before the old one closes, so that nothing slips through in between.
            val opened = open(app)
            close()
            hold = opened
            Hold.mutableOnlineApp.value = app.takeIf { opened != null }
        }
        val works = app != null && hold != null
        if (!works) shutDown()
        return works
    }

    private fun close() {
        hold?.close()
        hold = null
        Hold.mutableOnlineApp.value = null
    }

    /** Another VPN took over, or the user disconnected this one in Android's settings. */
    override fun onRevoke() {
        mainThread.post(::shutDown)
    }

    override fun onDestroy() {
        close()
        if (instance === this) instance = null
        super.onDestroy()
    }

    /** Android stays bound to a VPN service while its connection is open, so that has to close first. Main thread only. */
    private fun shutDown() {
        close()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /** Everything is routed here except for [app]. */
    private fun open(app: String): ParcelFileDescriptor? = try {
        val builder = Builder()
            .setSession(applicationContext.getString(R.string.hold_channel))
            .addAddress("10.111.222.1", 32)
            .addAddress("fd66:6172:616a::1", 128)
            .addDnsServer("10.111.222.2")
            .addRoute("0.0.0.0", 0)
            .addRoute("::", 0)
            .addDisallowedApplication(app)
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

    private fun showNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL, applicationContext.getString(R.string.hold_channel), NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_hisn)
            .setContentTitle(applicationContext.getString(R.string.hold_notification))
            .setOngoing(true)
        packageManager.getLaunchIntentForPackage(packageName)?.let {
            notification.setContentIntent(PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE))
        }
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
        } else 0
        ServiceCompat.startForeground(this, 2, notification.build(), type)
    }

    companion object {
        private const val TAG = "HisnHold"
        private const val CHANNEL = "hold"
        private const val PLAY_SERVICES = "com.google.android.gms"

        private var instance: HoldService? = null

        internal val isRunning get() = instance?.hold != null

        /** Follows a change of what is wanted, and ends the service if nothing is. Main thread only. */
        internal fun refresh() {
            instance?.update()
        }
    }
}
