package com.kvrae.faraj.guard

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kvrae.faraj.R
import com.kvrae.faraj.capture.ProtectionService
import com.kvrae.faraj.data.settings.SettingsStore
import com.kvrae.faraj.domain.protection.Alert
import com.kvrae.faraj.domain.protection.alertFor
import com.kvrae.faraj.setup.SetupScreens
import java.util.Date

/** Tells the user when screen protection is off although they want it on. */
object ProtectionAlerts {
    private const val STOPPED_CHANNEL = "stopped"
    private const val BREAK_CHANNEL = "break"
    private const val NOTIFICATION_ID = 3
    private const val REMIND_EVERY_MS = 5 * 60_000L

    fun canNotify(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun isServiceOn(context: Context): Boolean {
        val ours = ComponentName(context, ProtectionService::class.java)
        return Settings.Secure.getString(
            context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty().split(':').any { ComponentName.unflattenFromString(it) == ours }
    }

    /** Brings the notification and the next reminder in line with reality. */
    fun refresh(context: Context, remind: Boolean = false) {
        val settings = SettingsStore.get(context).settings.value
        val now = System.currentTimeMillis()
        val alarms = context.getSystemService(AlarmManager::class.java)
        val check = PendingIntent.getBroadcast(
            context, 0, Intent(context, GuardReceiver::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val wanted = settings.active && settings.everStarted
        when (alertFor(wanted, isServiceOn(context), settings.breakUntil, now)) {
            Alert.NONE -> {
                alarms.cancel(check)
                NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            }
            Alert.ON_BREAK -> {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, settings.breakUntil, check)
                val end = DateFormat.getTimeFormat(context).format(Date(settings.breakUntil))
                notify(
                    context, BREAK_CHANNEL, context.getString(R.string.break_title),
                    context.getString(R.string.break_notification, end), remind
                )
            }
            Alert.STOPPED -> {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, now + REMIND_EVERY_MS, check)
                notify(
                    context, STOPPED_CHANNEL, context.getString(R.string.stopped_title),
                    context.getString(R.string.stopped_body), remind
                )
            }
        }
    }

    private fun notify(context: Context, channel: String, title: String, text: String, remind: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannels(
                listOf(
                    NotificationChannel(
                        STOPPED_CHANNEL, context.getString(R.string.stopped_channel),
                        NotificationManager.IMPORTANCE_HIGH
                    ),
                    NotificationChannel(
                        BREAK_CHANNEL, context.getString(R.string.break_title),
                        NotificationManager.IMPORTANCE_LOW
                    )
                )
            )
        }
        val turnOn = PendingIntent.getActivity(
            context, 1,
            SetupScreens.accessibilityIntent(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        NotificationManagerCompat.from(context).notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_shield)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(
                    if (channel == STOPPED_CHANNEL) NotificationCompat.PRIORITY_HIGH
                    else NotificationCompat.PRIORITY_LOW
                )
                .setContentIntent(turnOn)
                .addAction(0, context.getString(R.string.turn_back_on), turnOn)
                .setOngoing(true)
                .setOnlyAlertOnce(!remind)
                .build()
        )
    }
}

/** Runs after a restart, after an app update, and when a reminder is due. */
class GuardReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) =
        ProtectionAlerts.refresh(context, remind = true)
}
