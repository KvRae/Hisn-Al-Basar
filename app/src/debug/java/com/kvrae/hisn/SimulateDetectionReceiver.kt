package com.kvrae.hisn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kvrae.hisn.blocking.PeopleBlur
import com.kvrae.hisn.capture.ScreenWatcher
import com.kvrae.hisn.data.settings.SettingsStore

/** adb shell am broadcast -n com.kvrae.hisn/.SimulateDetectionReceiver [--ez blur true|false] [--ez old true|false] */
class SimulateDetectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Blurs as on Android 11 to 13, once the service is switched on again.
        if (intent.hasExtra("old")) PeopleBlur.seesBehind = !intent.getBooleanExtra("old", false)
        else if (intent.hasExtra("blur")) {
            val on = intent.getBooleanExtra("blur", false)
            SettingsStore.get(context).update { it.copy(blurPeople = on) }
        } else ScreenWatcher.simulateDetection = true
    }
}
