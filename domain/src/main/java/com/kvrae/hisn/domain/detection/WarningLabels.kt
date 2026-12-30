package com.kvrae.hisn.domain.detection

import com.kvrae.hisn.domain.sites.hostIn

/**
 * Recognises what apps and browsers write next to adult content: a label such as "NSFW", or the name
 * or address of a porn site. Only short texts count, because an article may well mention these words.
 */
class WarningLabels(private val isAdultSite: (host: String) -> Boolean) {

    fun matches(text: CharSequence): Boolean {
        if (text.length !in SHORTEST..LONGEST) return false
        val label = text.trim().toString().lowercase()
        if (label in AGE_LABELS) return true
        if (label.split(BETWEEN_WORDS).any { it in WORDS }) return true
        return hostIn(label)?.let(isAdultSite) == true
    }

    private companion object {
        const val SHORTEST = 3
        const val LONGEST = 80
        val AGE_LABELS = setOf("18+", "+18", "١٨+", "+١٨")
        val WORDS = setOf("nsfw", "pornhub", "xvideos", "xnxx", "xhamster", "redtube", "youporn")
        val BETWEEN_WORDS = Regex("[^\\p{L}\\p{N}]+")
    }
}
