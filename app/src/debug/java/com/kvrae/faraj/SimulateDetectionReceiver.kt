package com.kvrae.faraj

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kvrae.faraj.capture.ProtectionService
import com.kvrae.faraj.data.settings.SettingsStore

/** adb shell am broadcast -n com.kvrae.faraj/.SimulateDetectionReceiver [--ez blur true|false] */
class SimulateDetectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.hasExtra("blur")) {
            val on = intent.getBooleanExtra("blur", false)
            SettingsStore.get(context).update { it.copy(blurPeople = on) }
        } else ProtectionService.simulateDetection = true
    }
}
