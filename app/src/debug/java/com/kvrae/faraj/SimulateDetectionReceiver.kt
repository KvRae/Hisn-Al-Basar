package com.kvrae.faraj

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kvrae.faraj.capture.ProtectionService

/** adb shell am broadcast -n com.kvrae.faraj/.SimulateDetectionReceiver */
class SimulateDetectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ProtectionService.simulateDetection = true
    }
}
