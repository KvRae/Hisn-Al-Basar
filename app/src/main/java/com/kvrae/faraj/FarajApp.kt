package com.kvrae.faraj

import android.app.Application
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.kvrae.faraj.data.detection.ScanEngine
import com.kvrae.faraj.data.settings.SettingsStore
import com.kvrae.faraj.domain.detection.EngineState
import com.kvrae.faraj.guard.ProtectionAlerts
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class FarajApp : Application() {
    private val scope = MainScope()

    override fun onCreate() {
        super.onCreate()
        // Notices when someone switches the accessibility service off, while our process is alive.
        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES), false,
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) = ProtectionAlerts.refresh(this@FarajApp)
            }
        )
        scope.launch {
            SettingsStore.get(this@FarajApp).settings.collect { ProtectionAlerts.refresh(this@FarajApp) }
        }
        scope.launch {
            ScanEngine.state.map { it is EngineState.Failed }.distinctUntilChanged()
                .collect { ProtectionAlerts.refresh(this@FarajApp) }
        }
    }
}
