package com.kvrae.hisn.update

import com.kvrae.hisn.domain.settings.Language

/** A version that people can download. [sha256] is the fingerprint of its file, and [notes] tell what is new. */
data class Release(val version: String, val file: String, val size: Long, val sha256: String, val notes: String) {

    fun isNewerThan(installed: String): Boolean {
        val new = numbers(version) ?: return false
        val old = numbers(installed) ?: return false
        return new.zip(old).firstOrNull { (a, b) -> a != b }?.let { (a, b) -> a > b } ?: false
    }

    /** What is new, in one language. The page of the release has all of them, one below the other. */
    fun notesIn(language: Language): String {
        val title = if (language == Language.ARABIC) "العربية" else "English"
        return notes.lines().dropWhile { it.trim() != "### $title" }.drop(1)
            .takeWhile { !it.startsWith("#") && it.trim() != "---" }.joinToString("\n").trim()
    }

    companion object {
        /** Only from here, whatever an answer says. */
        const val DOWNLOADS = "https://github.com/KvRae/hisn-al-basar-website/releases/download/"

        /** The three numbers of a version such as 1.0.2, or null for anything else. */
        private fun numbers(version: String): List<Int>? =
            version.split(".").map { it.toIntOrNull() ?: return null }.takeIf { it.size == 3 }
    }
}

/** Whether to look again. A clock that was set back must not stop it for good. */
fun isTimeToLook(last: Long, now: Long) = now - last !in 0 until DAY_MS

private const val DAY_MS = 24 * 60 * 60 * 1000L
