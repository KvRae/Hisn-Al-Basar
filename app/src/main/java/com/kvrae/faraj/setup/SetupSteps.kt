package com.kvrae.faraj.setup

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.kvrae.faraj.R
import com.kvrae.faraj.capture.ProtectionService

/** [confirmedByUser] marks settings that Android doesn't let us read. */
enum class SetupStep(val required: Boolean, val confirmedByUser: Boolean) {
    ACCESSIBILITY(required = true, confirmedByUser = false),
    SCREEN_CAPTURE(required = true, confirmedByUser = false),
    NOTIFICATIONS(required = false, confirmedByUser = false),
    AUTOSTART(required = false, confirmedByUser = true),
    BATTERY(required = false, confirmedByUser = true),
}

val isXiaomi: Boolean
    get() = Build.MANUFACTURER.lowercase() in setOf("xiaomi", "redmi", "poco")

/** The steps this phone needs, in the order they are shown. */
fun stepsFor(needsCapture: Boolean, xiaomi: Boolean): List<SetupStep> = buildList {
    add(SetupStep.ACCESSIBILITY)
    if (needsCapture) add(SetupStep.SCREEN_CAPTURE)
    add(SetupStep.NOTIFICATIONS)
    if (xiaomi) add(SetupStep.AUTOSTART)
    add(SetupStep.BATTERY)
}

/** Opens the closest settings screen that exists on this phone. */
object SetupScreens {
    fun openAccessibility(context: Context) {
        ProtectionService.returnToAppWhenEnabled = true
        context.openFirst(accessibilityIntent(context))
    }

    fun openNotifications(context: Context) {
        val app = context.appDetails()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) context.openFirst(app)
        else context.openFirst(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            app
        )
    }

    fun accessibilityIntent(context: Context): Intent {
        val service = ComponentName(context, ProtectionService::class.java).flattenToString()
        // Many phones use this undocumented extra to scroll to and highlight our entry.
        val key = ":settings:fragment_args_key"
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .putExtra(key, service)
            .putExtra(":settings:show_fragment_args", android.os.Bundle().apply { putString(key, service) })
    }

    fun openAutostart(context: Context) = context.openFirst(
        Intent().setClassName(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity"
        ),
        context.appDetails()
    )

    fun openBattery(context: Context) {
        val xiaomi = Intent()
            .setClassName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")
            .putExtra("package_name", context.packageName)
            .putExtra("package_label", context.getString(R.string.app_name))
        val standard = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        if (isXiaomi) context.openFirst(xiaomi, standard, context.appDetails())
        else context.openFirst(standard, context.appDetails())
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
                Log.i("FarajSetup", "Not on this phone: $intent", e)
            } catch (e: SecurityException) {
                Log.i("FarajSetup", "Not allowed: $intent", e)
            }
        }
    }
}
