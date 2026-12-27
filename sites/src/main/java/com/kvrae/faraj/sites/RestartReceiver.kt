package com.kvrae.faraj.sites

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Brings site blocking back after a restart or an app update. */
class RestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val expected = intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (expected && SiteBlocking.isEnabled(context) &&
            SiteBlocking.permissionIntent(context) == null
        ) SiteBlocking.start(context)
    }
}
