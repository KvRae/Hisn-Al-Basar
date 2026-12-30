package com.kvrae.hisn

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Resources
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.kvrae.hisn.channel.strongLock
import com.kvrae.hisn.capture.ProtectionService
import com.kvrae.hisn.data.detection.ScanEngine
import com.kvrae.hisn.data.settings.SettingsStore
import com.kvrae.hisn.data.settings.inLanguage
import com.kvrae.hisn.domain.detection.EngineState
import com.kvrae.hisn.domain.protection.BreakPolicy
import com.kvrae.hisn.guard.GuardReceiver
import com.kvrae.hisn.guard.HoldKeeper
import com.kvrae.hisn.guard.ProtectionAlerts
import com.kvrae.hisn.guard.SiteAlerts
import com.kvrae.hisn.guard.WaitKeeper
import com.kvrae.hisn.sites.SiteBlocking
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class HisnApp : Application() {
    private val scope = MainScope()
    private var localized: Context? = null

    /** Services and notifications read their texts here, so that they follow the chosen language. */
    override fun getResources(): Resources = localized?.resources ?: super.getResources()

    override fun onCreate() {
        super.onCreate()
        val settings = SettingsStore.get(this).settings
        localized = baseContext.inLanguage(settings.value.language)
        // Notices when someone switches the accessibility service off, while our process is alive.
        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES), false,
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) = ProtectionAlerts.refresh(this@HisnApp)
            }
        )
        scope.launch {
            settings.collect {
                localized = baseContext.inLanguage(it.language)
                // Whoever stops protection altogether must not stay offline.
                if (!it.active) SiteBlocking.release(this@HisnApp)
                strongLock.refresh(this@HisnApp)
                HoldKeeper.refresh(this@HisnApp)
                ProtectionAlerts.refresh(this@HisnApp)
            }
        }
        // Reminders that came while the phone was locked are easily missed.
        ContextCompat.registerReceiver(
            this, GuardReceiver(), IntentFilter(Intent.ACTION_USER_PRESENT), ContextCompat.RECEIVER_NOT_EXPORTED
        )
        scope.launch {
            // On time while our process is alive. Android's alarm can be minutes late.
            settings.map { it.breakUntil }.distinctUntilChanged().collectLatest { until ->
                val left = until - System.currentTimeMillis()
                if (left !in 0..BreakPolicy.LENGTH_MS) return@collectLatest
                delay(left + 100)
                ProtectionAlerts.refresh(this@HisnApp, remind = true)
            }
        }
        scope.launch {
            // Also when it stops or comes back without a change in Android's settings.
            ProtectionService.connected.collect { ProtectionAlerts.refresh(this@HisnApp) }
        }
        scope.launch { SiteAlerts.run(this@HisnApp) }
        scope.launch { WaitKeeper.run(this@HisnApp) }
        scope.launch {
            ScanEngine.state.map { it is EngineState.Failed }.distinctUntilChanged()
                .collect { ProtectionAlerts.refresh(this@HisnApp) }
        }
    }
}
