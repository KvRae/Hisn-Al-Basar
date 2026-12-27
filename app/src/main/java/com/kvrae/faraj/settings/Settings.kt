package com.kvrae.faraj.settings

import android.content.Context
import androidx.core.content.edit
import com.kvrae.faraj.domain.detection.Strictness
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Settings(
    val consented: Boolean = false,
    val enabled: Boolean = false,
    val strictness: Strictness = Strictness.STRICT,
    val thorough: Boolean = false,
    /** Blur pictures of people, but leave the app open. */
    val blurPeople: Boolean = false,
    /** Optional setup steps the user says are done; Android gives us no way to check them. */
    val confirmedSteps: Set<String> = emptySet(),
    /** Screen protection has worked before, so if it is off now, it stopped. */
    val everStarted: Boolean = false,
    /** Packages that are never scanned. */
    val trustedApps: Set<String> = emptySet(),
    /** When recent banking breaks began, and when the current one ends (wall clock). */
    val breakStarts: Set<Long> = emptySet(),
    val breakUntil: Long = 0,
) {
    val active get() = consented && enabled
}

class SettingsStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(
        Settings(
            consented = prefs.getBoolean("consented", false),
            enabled = prefs.getBoolean("enabled", false),
            strictness = Strictness.entries.find { it.name == prefs.getString("strictness", null) }
                ?: Strictness.STRICT,
            thorough = prefs.getBoolean("thorough", false),
            blurPeople = prefs.getBoolean("blurPeople", false),
            confirmedSteps = prefs.getStringSet("confirmedSteps", null)?.toSet().orEmpty(),
            everStarted = prefs.getBoolean("everStarted", false),
            trustedApps = prefs.getStringSet("trustedApps", null)?.toSet().orEmpty(),
            breakStarts = prefs.getStringSet("breakStarts", null).orEmpty()
                .mapNotNull { it.toLongOrNull() }.toSet(),
            breakUntil = prefs.getLong("breakUntil", 0),
        )
    )
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    /** Call on the main thread. */
    fun update(change: (Settings) -> Settings) {
        val new = change(_settings.value)
        _settings.value = new
        prefs.edit {
            putBoolean("consented", new.consented)
            putBoolean("enabled", new.enabled)
            putString("strictness", new.strictness.name)
            putBoolean("thorough", new.thorough)
            putBoolean("blurPeople", new.blurPeople)
            putStringSet("confirmedSteps", new.confirmedSteps)
            putBoolean("everStarted", new.everStarted)
            putStringSet("trustedApps", new.trustedApps)
            putStringSet("breakStarts", new.breakStarts.map { it.toString() }.toSet())
            putLong("breakUntil", new.breakUntil)
        }
    }

    companion object {
        @Volatile private var instance: SettingsStore? = null

        fun get(context: Context): SettingsStore = instance ?: synchronized(this) {
            instance ?: SettingsStore(context.applicationContext).also { instance = it }
        }
    }
}
