package com.kvrae.hisn.setup

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.AppOpsManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.util.Log
import com.kvrae.hisn.domain.setup.PhoneSettings
import com.kvrae.hisn.guard.ProtectionAlerts

/** Reads the switches themselves, because the user can change them outside Hisn at any time. */
fun readPhoneSettings(context: Context) = PhoneSettings(
    accessibility = ProtectionAlerts.isServiceOn(context),
    notifications = ProtectionAlerts.canNotify(context),
    autostart = if (isXiaomi) startsWithXiaomi(context) else null,
    battery = runsWithoutLimits(context),
)

private fun runsWithoutLimits(context: Context): Boolean {
    val isRestricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
        context.getSystemService(ActivityManager::class.java).isBackgroundRestricted
    val power = context.getSystemService(PowerManager::class.java)
    return !isRestricted && power.isIgnoringBatteryOptimizations(context.packageName)
}

/** Xiaomi keeps its autostart switch as one more app operation, which has no public name. */
@SuppressLint("DiscouragedPrivateApi")
private fun startsWithXiaomi(context: Context): Boolean? = try {
    val number = Int::class.javaPrimitiveType
    val check = AppOpsManager::class.java.getMethod("checkOpNoThrow", number, number, String::class.java)
    val ops = context.getSystemService(AppOpsManager::class.java)
    when (check.invoke(ops, XIAOMI_AUTOSTART, Process.myUid(), context.packageName)) {
        AppOpsManager.MODE_ALLOWED -> true
        AppOpsManager.MODE_IGNORED, AppOpsManager.MODE_ERRORED -> false
        else -> null
    }
} catch (e: ReflectiveOperationException) {
    Log.i("HisnSetup", "This phone doesn't tell about autostart", e)
    null
}

private const val XIAOMI_AUTOSTART = 10008
