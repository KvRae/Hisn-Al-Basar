package com.kvrae.faraj.domain.settings

/**
 * The app opens in Arabic on every phone; English is a choice. [ownName] is how its speakers write
 * it. Arabic keeps the digits 0 to 9, because the texts themselves use them.
 */
enum class Language(val tag: String, val ownName: String) {
    ARABIC("ar-u-nu-latn", "العربية"),
    ENGLISH("en", "English"),
}
