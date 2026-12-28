package com.kvrae.hisn.ui.waiting

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.hisn.data.settings.SettingsStore
import com.kvrae.hisn.data.waiting.PinResult
import com.kvrae.hisn.data.waiting.TrustedPerson
import com.kvrae.hisn.domain.waiting.WaitingChange
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.guard.WaitKeeper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Setting up the waiting time, and everything that can be done while something waits. */
class WaitViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = SettingsStore.get(app)
    private val person = TrustedPerson.get(app)
    val hasPerson: StateFlow<Boolean> = person.exists

    private val _answer = MutableStateFlow<PinResult?>(null)
    val answer: StateFlow<PinResult?> = _answer.asStateFlow()

    /** Only possible while there is no wait: a new PIN could otherwise end it at once. */
    fun start(hours: Int, pin: String?) {
        if (repository.settings.value.waitHours != 0) return
        viewModelScope.launch {
            if (pin == null) person.forget() else person.setPin(pin)
            repository.update { it.copy(waitHours = hours) }
        }
    }

    fun askForSitesOff() =
        repository.update { WaitingTime.askForSitesOff(it, System.currentTimeMillis()) }

    fun cancel(change: WaitingChange) = repository.update { it.copy(waiting = it.waiting - change) }

    fun cancelAll() = repository.update { it.copy(waiting = emptyList()) }

    fun unlock(pin: String) {
        viewModelScope.launch {
            val result = person.check(pin)
            _answer.value = result
            if (result == PinResult.RIGHT) WaitKeeper.applyAll(getApplication())
        }
    }

    fun forgetAnswer() {
        _answer.value = null
    }
}
