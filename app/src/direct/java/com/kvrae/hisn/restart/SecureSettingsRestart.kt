package com.kvrae.hisn.restart

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings.Secure
import android.util.Log
import androidx.compose.runtime.Composable
import com.kvrae.hisn.capture.ProtectionService
import com.kvrae.hisn.channel.SelfRestart

/** Changes Android's own setting. Hisn uses the permission for nothing else. */
object SecureSettingsRestart : SelfRestart {
    override fun isAllowed(context: Context) =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    override fun switchOn(context: Context) = change(context) { list, ours, isOurs -> list.with(ours, isOurs) }

    override fun switchOff(context: Context) {
        change(context) { list, _, isOurs -> list.without(isOurs) }
    }

    private fun change(context: Context, new: (ServiceList, String, (String) -> Boolean) -> String): Boolean {
        if (!isAllowed(context)) return false
        val ours = ComponentName(context, ProtectionService::class.java)
        val resolver = context.contentResolver
        return try {
            val list = ServiceList(Secure.getString(resolver, Secure.ENABLED_ACCESSIBILITY_SERVICES))
            val names = new(list, ours.flattenToString()) { ComponentName.unflattenFromString(it) == ours }
            Secure.putString(resolver, Secure.ENABLED_ACCESSIBILITY_SERVICES, names) &&
                Secure.putInt(resolver, Secure.ACCESSIBILITY_ENABLED, if (names.isEmpty()) 0 else 1)
        } catch (e: SecurityException) {
            // The permission can be taken back at any moment, and some phones refuse in spite of it.
            Log.w("HisnRestart", "Android refused", e)
            false
        }
    }

    @Composable override fun Explanation() = RestartExplanation()
}
