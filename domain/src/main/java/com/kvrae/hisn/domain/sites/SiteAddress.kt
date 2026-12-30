package com.kvrae.hisn.domain.sites

import java.net.IDN

/**
 * The host in a web address, however it is written: with or without "https://", a path or a port. Null if [text] is no
 * address. Names in other scripts come back in the form that browsers use inside, so that both forms are the same.
 */
fun hostIn(text: String): String? {
    val address = text.trim { it.isWhitespace() || it in DIRECTION_MARKS }.lowercase()
    if (address.any(Char::isWhitespace)) return null
    val host = address.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore('#')
        .substringAfterLast('@').substringBefore(':').removeSuffix(".")
    val name = runCatching { IDN.toASCII(host) }.getOrNull() ?: return null
    return name.takeIf(HOST::matches)
}

private val HOST = Regex("([a-z0-9_-]+\\.)+(xn--[a-z0-9-]+|[a-z]{2,})")

/** Browsers put them around an address on an Arabic page. */
private const val DIRECTION_MARKS = "\u200E\u200F\u202A\u202B\u202C\u2066\u2067\u2068\u2069"
