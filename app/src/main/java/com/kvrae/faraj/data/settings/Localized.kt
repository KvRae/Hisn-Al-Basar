package com.kvrae.faraj.data.settings

import android.content.Context
import android.content.res.Configuration
import com.kvrae.faraj.domain.settings.Language
import java.util.Locale

/** The same context, with texts and layout direction for [language] instead of the phone's. */
fun Context.inLanguage(language: Language): Context = createConfigurationContext(
    Configuration(resources.configuration).apply { setLocale(Locale.forLanguageTag(language.tag)) }
)
