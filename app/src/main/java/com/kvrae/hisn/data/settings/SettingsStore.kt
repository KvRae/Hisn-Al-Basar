package com.kvrae.hisn.data.settings

import android.content.Context
import androidx.core.content.edit
import com.kvrae.hisn.BuildConfig
import com.kvrae.hisn.domain.detection.BlurStrength
import com.kvrae.hisn.domain.detection.BlurTarget
import com.kvrae.hisn.domain.detection.Strictness
import com.kvrae.hisn.domain.settings.Daylight
import com.kvrae.hisn.domain.settings.Language
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.settings.SettingsRepository
import com.kvrae.hisn.domain.waiting.WaitingChange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore private constructor(context: Context) : SettingsRepository {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(
        Settings(
            language = Language.entries.find { it.name == prefs.getString("language", null) }
                ?: Language.ARABIC,
            daylight = Daylight.entries.find { it.name == prefs.getString("daylight", null) }
                ?: Daylight.PHONE,
            consented = prefs.getBoolean("consented", false),
            enabled = prefs.getBoolean("enabled", false),
            storyTold = prefs.getBoolean("storyTold", false),
            readText = if (prefs.contains("readText")) prefs.getBoolean("readText", false) else null,
            strictness = Strictness.entries.find { it.name == prefs.getString("strictness", null) }
                ?: Strictness.STRICT,
            thorough = prefs.getBoolean("thorough", false),
            blurPeople = prefs.getBoolean("blurPeople", false),
            blurTarget = BlurTarget.entries.find { it.name == prefs.getString("blurTarget", null) }
                ?: BlurTarget.EVERYONE,
            blurStrength = BlurStrength.entries.find { it.name == prefs.getString("blurStrength", null) }
                ?: BlurStrength.MEDIUM,
            blurWide = prefs.getBoolean("blurWide", false),
            blurWhole = prefs.getBoolean("blurWhole", false),
            blurSmall = prefs.getBoolean("blurSmall", false),
            confirmedSteps = prefs.getStringSet("confirmedSteps", null)?.toSet().orEmpty(),
            everStarted = prefs.getBoolean("everStarted", false),
            trustedApps = prefs.getStringSet("trustedApps", null)?.toSet().orEmpty(),
            ownSites = prefs.getStringSet("ownSites", null)?.toSet().orEmpty(),
            breakStarts = prefs.getStringSet("breakStarts", null).orEmpty()
                .mapNotNull { it.toLongOrNull() }.toSet(),
            breakUntil = prefs.getLong("breakUntil", 0),
            waitHours = prefs.getInt("waitHours", 0),
            prayersEndWait = prefs.getBoolean("tapsEndWait", true),
            waiting = prefs.getStringSet("waiting", null).orEmpty()
                .mapNotNull(WaitingChange::decode).sortedBy { it.readyAt },
            strongLock = BuildConfig.STRONG_LOCK && prefs.getBoolean("strongLock", false),
        )
    )
    override val settings: StateFlow<Settings> = _settings.asStateFlow()

    override fun update(change: (Settings) -> Settings) {
        val new = change(_settings.value)
        _settings.value = new
        prefs.edit {
            putString("language", new.language.name)
            putString("daylight", new.daylight.name)
            putBoolean("consented", new.consented)
            putBoolean("enabled", new.enabled)
            putBoolean("storyTold", new.storyTold)
            new.readText.let { if (it == null) remove("readText") else putBoolean("readText", it) }
            putString("strictness", new.strictness.name)
            putBoolean("thorough", new.thorough)
            putBoolean("blurPeople", new.blurPeople)
            putString("blurTarget", new.blurTarget.name)
            putString("blurStrength", new.blurStrength.name)
            putBoolean("blurWide", new.blurWide)
            putBoolean("blurWhole", new.blurWhole)
            putBoolean("blurSmall", new.blurSmall)
            putStringSet("confirmedSteps", new.confirmedSteps)
            putBoolean("everStarted", new.everStarted)
            putStringSet("trustedApps", new.trustedApps)
            putStringSet("ownSites", new.ownSites)
            putStringSet("breakStarts", new.breakStarts.map { it.toString() }.toSet())
            putLong("breakUntil", new.breakUntil)
            putInt("waitHours", new.waitHours)
            putBoolean("tapsEndWait", new.prayersEndWait)
            putStringSet("waiting", new.waiting.map { it.encode() }.toSet())
            if (BuildConfig.STRONG_LOCK) putBoolean("strongLock", new.strongLock)
        }
    }

    companion object {
        @Volatile private var instance: SettingsStore? = null

        fun get(context: Context): SettingsStore = instance ?: synchronized(this) {
            instance ?: SettingsStore(context.applicationContext).also { instance = it }
        }
    }
}
