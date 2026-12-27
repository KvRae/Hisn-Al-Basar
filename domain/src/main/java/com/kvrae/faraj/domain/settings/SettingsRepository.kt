package com.kvrae.faraj.domain.settings

import kotlinx.coroutines.flow.StateFlow

/** Where the user's choices are kept. */
interface SettingsRepository {
    val settings: StateFlow<Settings>

    /** Call on the main thread. */
    fun update(change: (Settings) -> Settings)
}
