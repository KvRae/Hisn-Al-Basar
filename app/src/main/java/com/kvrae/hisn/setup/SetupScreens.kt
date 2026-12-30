package com.kvrae.hisn.setup

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import com.kvrae.hisn.R
import com.kvrae.hisn.capture.ProtectionService
import com.kvrae.hisn.channel.strongLock
import com.kvrae.hisn.data.settings.SettingsStore

val isXiaomi: Boolean
    get() = Build.MANUFACTURER.lowercase() in setOf("xiaomi", "redmi", "poco")

/** Opens the closest settings screen that exists on this phone. */
object SetupScreens {
    fun openAccessibility(context: Context) {
        ProtectionService.returnToAppWhenEnabled = true
        context.openFirst(accessibilityIntent(context), Intent(Settings.ACTION_SETTINGS))
        // Stays for a moment on top of Android's settings, where our own page can't be seen.
        val way = wayToSwitch(context)
        val text = context.getString(
            if (way.more == null) R.string.way_toast else R.string.way_toast_more,
            inSentence(way.more ?: way.heading), inSentence(way.app)
        )
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }

    fun openNotifications(context: Context) = context.openFirst(
        Intent("android.settings.APP_NOTIFICATION_SETTINGS")
            .putExtra("android.provider.extra.APP_PACKAGE", context.packageName)
            // Android 7 knows the same page, under names of its own.
            .putExtra("app_package", context.packageName)
            .putExtra("app_uid", context.applicationInfo.uid),
        context.lastResort()
    )

    fun accessibilityIntent(context: Context): Intent {
        val service = ComponentName(context, ProtectionService::class.java).flattenToString()
        val place = context.placeOfSwitch(service)
        // Many phones use this undocumented extra to scroll to and highlight our entry.
        val key = ":settings:fragment_args_key"
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .putExtra(key, place)
            .putExtra(":settings:show_fragment_args", android.os.Bundle().apply { putString(key, place) })
    }

    fun appInfoIntent(context: Context) = context.appDetails()

    fun openAppInfo(context: Context) = context.openFirst(appInfoIntent(context))

    fun openVpn(context: Context) = context.openFirst(
        Intent(Settings.ACTION_VPN_SETTINGS), Intent(Settings.ACTION_SETTINGS)
    )

    fun openAutostart(context: Context) = context.openFirst(
        Intent().setClassName(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity"
        ),
        context.lastResort()
    )

    fun openBattery(context: Context) {
        val xiaomi = Intent()
            .setClassName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")
            .putExtra("package_name", context.packageName)
            .putExtra("package_label", context.getString(R.string.app_name))
        val standard = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        if (isXiaomi) context.openFirst(xiaomi, standard, context.lastResort())
        // Android's list of all apps is hard to find on a Samsung. Their choice is on the app's own page.
        else if (isSamsung) context.openFirst(context.lastResort())
        else context.openFirst(standard, context.lastResort())
    }

    /** Hisn's page in the settings, unless the strong lock would lead straight out of it again. */
    private fun Context.lastResort(): Intent {
        val isHeldBack = ProtectionService.connected.value && strongLock.holds(SettingsStore.get(this).settings.value)
        return if (isHeldBack) Intent(Settings.ACTION_SETTINGS) else appDetails()
    }

    private fun Context.appDetails() = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)
    )

    private fun Context.openFirst(vararg intents: Intent) {
        for (intent in intents) {
            try {
                startActivity(intent)
                return
            } catch (e: ActivityNotFoundException) {
                Log.i("HisnSetup", "Not on this phone: $intent", e)
            } catch (e: SecurityException) {
                Log.i("HisnSetup", "Not allowed: $intent", e)
            }
        }
    }
}
