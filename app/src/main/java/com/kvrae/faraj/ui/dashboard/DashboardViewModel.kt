package com.kvrae.faraj.ui.dashboard

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.faraj.capture.ProtectionService
import com.kvrae.faraj.capture.ScreenCaptureService
import com.kvrae.faraj.data.detection.ScanEngine
import com.kvrae.faraj.data.detection.ScanLog
import com.kvrae.faraj.data.photos.decodePhoto
import com.kvrae.faraj.data.settings.SettingsStore
import com.kvrae.faraj.domain.detection.ScanEntry
import com.kvrae.faraj.domain.detection.ScanResult
import com.kvrae.faraj.domain.protection.BreakPolicy
import com.kvrae.faraj.domain.settings.Language
import com.kvrae.faraj.domain.settings.Settings
import com.kvrae.faraj.domain.settings.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Connects the screens to settings, services and the model. */
class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: SettingsRepository = SettingsStore.get(app)

    val state: StateFlow<DashboardState> = combine(
        repository.settings, ProtectionService.connected, ScreenCaptureService.running,
        ScanEngine.state, clock()
    ) { settings, serviceOn, capture, engine, now ->
        DashboardState(settings, serviceOn, capture != null, engine, now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), currentState())

    val scans: StateFlow<List<ScanEntry>> = ScanLog.entries

    private val _photo = MutableStateFlow<PhotoTestResult?>(null)
    val photo: StateFlow<PhotoTestResult?> = _photo.asStateFlow()

    init {
        viewModelScope.launch { ScanEngine.load(app) }
    }

    fun update(change: (Settings) -> Settings) = repository.update(change)

    fun setLanguage(language: Language) = update { it.copy(language = language) }

    fun acceptDisclosure() = update { it.copy(consented = true, enabled = true) }

    fun setProtection(on: Boolean) {
        update { it.copy(enabled = on) }
        if (!on) ScreenCaptureService.stop(getApplication())
    }

    fun startBreak() {
        val start = System.currentTimeMillis()
        update {
            it.copy(
                breakStarts = BreakPolicy.recent(it.breakStarts, start) + start,
                breakUntil = start + BreakPolicy.LENGTH_MS
            )
        }
        ProtectionService.turnOff()
    }

    /** Checks one photo through the same pipeline, without needing any permission. */
    fun testPhoto(uri: Uri) {
        viewModelScope.launch {
            _photo.value = null
            val bitmap = withContext(Dispatchers.IO) { decodePhoto(getApplication(), uri) }
            val settings = repository.settings.value
            _photo.value =
                if (bitmap == null) PhotoTestResult.Unreadable
                else ScanEngine.scan(bitmap, settings.strictness, settings.thorough)
                    ?.let(PhotoTestResult::Scanned)
        }
    }

    private fun currentState() = DashboardState(
        repository.settings.value, ProtectionService.connected.value,
        ScreenCaptureService.running.value != null, ScanEngine.state.value,
        System.currentTimeMillis()
    )

    /** Lets a banking break end on the screen without any other change. */
    private fun clock() = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(5_000)
        }
    }
}

sealed interface PhotoTestResult {
    data object Unreadable : PhotoTestResult
    data class Scanned(val result: ScanResult) : PhotoTestResult
}
