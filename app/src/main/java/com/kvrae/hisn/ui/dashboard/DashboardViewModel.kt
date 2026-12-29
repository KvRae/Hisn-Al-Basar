package com.kvrae.hisn.ui.dashboard

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.hisn.capture.ProtectionService
import com.kvrae.hisn.capture.ScreenCaptureService
import com.kvrae.hisn.data.detection.ScanEngine
import com.kvrae.hisn.data.detection.ScanLog
import com.kvrae.hisn.data.photos.decodePhoto
import com.kvrae.hisn.data.settings.SettingsStore
import com.kvrae.hisn.domain.detection.ScanEntry
import com.kvrae.hisn.domain.detection.ScanResult
import com.kvrae.hisn.domain.protection.BreakPolicy
import com.kvrae.hisn.domain.settings.Language
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.settings.SettingsRepository
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.guard.WaitKeeper
import com.kvrae.hisn.sites.SiteBlocking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Connects the screens to settings, services and the model. */
class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: SettingsRepository = SettingsStore.get(app)

    val state: StateFlow<DashboardState> = combine(
        repository.settings, ProtectionService.connected, ScreenCaptureService.running,
        ScanEngine.state, clock()
    ) { settings, serviceOn, capture, engine, _ ->
        // Not the last tick, which may be older than a break that has just begun.
        DashboardState(settings, serviceOn, capture != null, engine, System.currentTimeMillis())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), currentState())

    val scans: StateFlow<List<ScanEntry>> = ScanLog.entries

    private val _photo = MutableStateFlow<PhotoTestResult?>(null)
    val photo: StateFlow<PhotoTestResult?> = _photo.asStateFlow()

    private val _breakFailed = MutableStateFlow(false)
    val breakFailed: StateFlow<Boolean> = _breakFailed.asStateFlow()

    init {
        viewModelScope.launch { ScanEngine.load(app) }
    }

    /** Returns false if part of the [change] has to wait or is locked. */
    fun update(change: (Settings) -> Settings): Boolean {
        val old = repository.settings.value
        val wanted = change(old)
        repository.update { WaitingTime.guard(old, wanted, System.currentTimeMillis()) }
        return repository.settings.value.copy(waiting = emptyList()) == wanted.copy(waiting = emptyList())
    }

    fun setLanguage(language: Language) {
        update { it.copy(language = language) }
    }

    fun acceptDisclosure() {
        update { it.copy(consented = true, enabled = true, readText = true) }
    }

    fun answerTextDisclosure(agreed: Boolean) {
        update { it.copy(readText = agreed) }
    }

    /** Returns false if turning it off has to wait. */
    fun setProtection(on: Boolean): Boolean =
        if (on) update { it.copy(enabled = true) } else WaitKeeper.turnOff(getApplication())

    /**
     * Screen checking only stops once every app except [app] is offline, and they stay offline until
     * it is back. Otherwise a break would be the easiest way around protection.
     */
    fun startBreak(app: String) {
        viewModelScope.launch {
            _breakFailed.value = false
            SiteBlocking.holdOthers(getApplication(), app)
            val held = withTimeoutOrNull(HOLD_TIMEOUT_MS) { SiteBlocking.onlineApp.first { it == app } }
            if (held != null) switchOffForBreak()
            else {
                SiteBlocking.release(getApplication())
                _breakFailed.value = true
            }
        }
    }

    private fun switchOffForBreak() {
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
            emit(Unit)
            delay(5_000)
        }
    }
}

private const val HOLD_TIMEOUT_MS = 5_000L

sealed interface PhotoTestResult {
    data object Unreadable : PhotoTestResult
    data class Scanned(val result: ScanResult) : PhotoTestResult
}
