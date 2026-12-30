package com.kvrae.hisn.guard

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
import android.os.SystemClock
import android.provider.Settings
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kvrae.hisn.R
import com.kvrae.hisn.capture.ProtectionService
import com.kvrae.hisn.channel.strongLock
import com.kvrae.hisn.data.detection.ScanEngine
import com.kvrae.hisn.data.settings.SettingsStore
import com.kvrae.hisn.domain.detection.EngineState
import com.kvrae.hisn.domain.protection.Alert
import com.kvrae.hisn.domain.protection.BreakPolicy
import com.kvrae.hisn.domain.protection.StuckWatch
import com.kvrae.hisn.domain.protection.alertFor
import com.kvrae.hisn.setup.Leaving
import com.kvrae.hisn.setup.SetupScreens
import com.kvrae.hisn.sites.SiteBlocking
import java.util.Date

/** Tells the user when screen protection is off although they want it on. */
object ProtectionAlerts {
    private const val STOPPED_CHANNEL = "stopped"
    private const val BREAK_CHANNEL = "break"
    private const val NOTIFICATION_ID = 3
    private const val RETRY_MS = 60_000L
    private const val REMIND_EVERY_MS = 5 * 60_000L

    /**
     * Nothing tells us that Android has given up on our service, so look now and then. This never wakes the
     * phone, and Android may be some minutes late.
     */
    private const val WATCH_EVERY_MS = 5 * 60_000L

    private val stuck = StuckWatch()

    /** Also false if only the warning that protection has stopped is switched off. */
    fun canNotify(context: Context): Boolean {
        val manager = NotificationManagerCompat.from(context)
        val warning = manager.getNotificationChannelCompat(STOPPED_CHANNEL)
        return manager.areNotificationsEnabled() && warning?.importance != NotificationManagerCompat.IMPORTANCE_NONE
    }

    fun isServiceOn(context: Context): Boolean {
        val ours = ComponentName(context, ProtectionService::class.java)
        return Settings.Secure.getString(
            context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty().split(':').any { ComponentName.unflattenFromString(it) == ours }
    }

    /** Brings the notification and the next reminder in line with reality. */
    fun refresh(caller: Context, remind: Boolean = false) {
        // A receiver's own context would write in the phone's language, not in the chosen one.
        val context = caller.applicationContext
        val settings = SettingsStore.get(context).settings.value
        val now = System.currentTimeMillis()
        val alarms = context.getSystemService(AlarmManager::class.java)
        val check = PendingIntent.getBroadcast(
            context, 0, Intent(context, GuardReceiver::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val wanted = settings.active && settings.everStarted
        val isOverdue = !ProtectionService.connected.value && BreakPolicy.isOverdue(settings.breakUntil, now)
        if (wanted && isOverdue && ComeBack.start(context, again = remind)) {
            // In case Hisn is ended before it has worked. If it fails, this runs again.
            return alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, now + RETRY_MS, check)
        }
        val modelFailed = ScanEngine.state.value is EngineState.Failed
        val isOn = isServiceOn(context)
        val isStuck = stuck.isStuck(wanted && isOn, ProtectionService.connected.value, SystemClock.elapsedRealtime())
        // Nobody has switched it off, so it may come back without asking.
        if (isStuck && ComeBack.start(context, again = remind)) {
            return alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, now + RETRY_MS, check)
        }
        when (alertFor(wanted, isOn, isStuck, modelFailed, settings.breakUntil, now)) {
            Alert.NONE -> {
                when {
                    !wanted -> alarms.cancel(check)
                    stuck.isDoubtful ->
                        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, now + StuckWatch.PATIENCE_MS, check)
                    else -> alarms.set(AlarmManager.RTC, now + WATCH_EVERY_MS, check)
                }
                NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            }
            Alert.ON_BREAK -> {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, settings.breakUntil, check)
                val end = DateFormat.getTimeFormat(context).format(Date(settings.breakUntil))
                notify(
                    context, BREAK_CHANNEL, context.getString(R.string.break_title),
                    context.getString(R.string.break_notification, end),
                    turnOnAction(context), remind
                )
            }
            Alert.STOPPED -> {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, now + REMIND_EVERY_MS, check)
                notify(
                    context, STOPPED_CHANNEL, context.getString(R.string.stopped_title),
                    context.getString(
                        if (SiteBlocking.heldFor(context) != null) R.string.stopped_offline else R.string.stopped_body
                    ), turnOnAction(context), remind
                )
            }
            Alert.STUCK -> {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, now + REMIND_EVERY_MS, check)
                notify(
                    context, STOPPED_CHANNEL, context.getString(R.string.stopped_title),
                    context.getString(R.string.stuck_body), turnOnAction(context), remind
                )
            }
            Alert.MODEL_MISSING -> {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, now + REMIND_EVERY_MS, check)
                notify(
                    context, STOPPED_CHANNEL, context.getString(R.string.stopped_title),
                    context.getString(R.string.model_missing_body),
                    if (strongLock.holds(settings)) leaveAction(context) else appInfoAction(context), remind
                )
            }
        }
    }

    /** Another warning than the one that [refresh] keeps up to date. */
    fun warn(context: Context, id: Int, title: String, text: String, onTap: PendingIntent) {
        val notification = builder(context, STOPPED_CHANNEL, title, text)
            .setPriority(NotificationCompat.PRIORITY_HIGH).setContentIntent(onTap).setOnlyAlertOnce(true)
        post(context, id, notification)
    }

    fun cancel(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)

    private fun turnOnAction(context: Context) =
        if (!ComeBack.isPossible(context)) action(context, 1, R.string.turn_back_on, SetupScreens.accessibilityIntent(context))
        else NotificationCompat.Action(
            0, context.getString(R.string.turn_back_on),
            PendingIntent.getBroadcast(
                context, 1, Intent(context, ComeBackReceiver::class.java), PendingIntent.FLAG_IMMUTABLE
            )
        )

    private fun appInfoAction(context: Context) =
        action(context, 2, R.string.app_info, SetupScreens.appInfoIntent(context))

    /** The strong lock leads out of the app info. Installing Hisn again starts with turning protection off. */
    private fun leaveAction(context: Context) = action(context, 3, R.string.leave_shortcut, Leaving.page(context))

    private fun action(context: Context, id: Int, label: Int, intent: Intent) =
        NotificationCompat.Action(
            0, context.getString(label),
            PendingIntent.getActivity(
                context, id, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )

    private fun notify(
        context: Context, channel: String, title: String, text: String,
        action: NotificationCompat.Action, remind: Boolean
    ) {
        post(
            context, NOTIFICATION_ID,
            builder(context, channel, title, text)
                .setPriority(
                    if (channel == STOPPED_CHANNEL) NotificationCompat.PRIORITY_HIGH
                    else NotificationCompat.PRIORITY_LOW
                )
                .setContentIntent(action.actionIntent)
                .addAction(action)
                .setOngoing(true)
                .setOnlyAlertOnce(!remind)
        )
    }

    private fun post(context: Context, id: Int, notification: NotificationCompat.Builder) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        createChannels(context)
        NotificationManagerCompat.from(context).notify(id, notification.build())
    }

    private fun createChannels(context: Context) {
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
    }

    private fun builder(context: Context, channel: String, title: String, text: String) =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_hisn)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
}

/** Runs after a restart, after an app update, when the phone is unlocked, and when a reminder is due. */
class GuardReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) =
        ProtectionAlerts.refresh(context, remind = true)
}

/** The user wants screen checking back now. */
class ComeBackReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!ComeBack.start(context, again = true)) ProtectionAlerts.refresh(context)
    }
}
