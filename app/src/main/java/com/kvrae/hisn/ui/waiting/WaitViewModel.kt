package com.kvrae.hisn.ui.waiting

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.kvrae.hisn.data.settings.SettingsStore
import com.kvrae.hisn.domain.waiting.WaitingChange
import com.kvrae.hisn.domain.waiting.WaitingTime
import com.kvrae.hisn.guard.WaitKeeper

/** Everything that can be done while something waits. */
class WaitViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = SettingsStore.get(app)

    fun askForSitesOff() =
        repository.update { WaitingTime.askForSitesOff(it, System.currentTimeMillis()) }

    fun cancel(change: WaitingChange) = repository.update { it.copy(waiting = it.waiting - change) }

    fun cancelAll() = repository.update { it.copy(waiting = emptyList()) }

    /** After all the prayers or istighfar. */
    fun allowNow() = WaitKeeper.applyAll(getApplication())
}
