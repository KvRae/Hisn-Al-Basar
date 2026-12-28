package com.kvrae.faraj.data.settings

import android.content.Context
import androidx.core.content.edit
import com.kvrae.faraj.domain.detection.BlurTarget
import com.kvrae.faraj.domain.detection.Strictness
import com.kvrae.faraj.domain.settings.Language
import com.kvrae.faraj.domain.settings.Settings
import com.kvrae.faraj.domain.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore private constructor(context: Context) : SettingsRepository {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(
        Settings(
            language = Language.entries.find { it.name == prefs.getString("language", null) }
                ?: Language.ARABIC,
            consented = prefs.getBoolean("consented", false),
            enabled = prefs.getBoolean("enabled", false),
            strictness = Strictness.entries.find { it.name == prefs.getString("strictness", null) }
                ?: Strictness.STRICT,
            thorough = prefs.getBoolean("thorough", false),
            blurPeople = prefs.getBoolean("blurPeople", false),
            blurTarget = BlurTarget.entries.find { it.name == prefs.getString("blurTarget", null) }
                ?: BlurTarget.EVERYONE,
            confirmedSteps = prefs.getStringSet("confirmedSteps", null)?.toSet().orEmpty(),
            everStarted = prefs.getBoolean("everStarted", false),
            trustedApps = prefs.getStringSet("trustedApps", null)?.toSet().orEmpty(),
            breakStarts = prefs.getStringSet("breakStarts", null).orEmpty()
                .mapNotNull { it.toLongOrNull() }.toSet(),
            breakUntil = prefs.getLong("breakUntil", 0),
        )
    )
    override val settings: StateFlow<Settings> = _settings.asStateFlow()

    override fun update(change: (Settings) -> Settings) {
        val new = change(_settings.value)
        _settings.value = new
        prefs.edit {
            putString("language", new.language.name)
            putBoolean("consented", new.consented)
            putBoolean("enabled", new.enabled)
            putString("strictness", new.strictness.name)
            putBoolean("thorough", new.thorough)
            putBoolean("blurPeople", new.blurPeople)
            putString("blurTarget", new.blurTarget.name)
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
