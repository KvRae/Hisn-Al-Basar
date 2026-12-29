package com.kvrae.hisn.domain.detection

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

    /** The host, if all of [label] is a web address. */
    private fun hostIn(label: String): String? {
        val host = label.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore(':')
        return host.takeIf { HOST.matches(it) }
    }

    private companion object {
        const val SHORTEST = 3
        const val LONGEST = 80
        val AGE_LABELS = setOf("18+", "+18", "١٨+", "+١٨")
        val WORDS = setOf("nsfw", "pornhub", "xvideos", "xnxx", "xhamster", "redtube", "youporn")
        val BETWEEN_WORDS = Regex("[^\\p{L}\\p{N}]+")
        val HOST = Regex("([a-z0-9-]+\\.)+[a-z]{2,}")
    }
}
