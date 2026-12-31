package com.kvrae.hisn.domain.sites

/** The sites that the user added to the built-in list. */
object OwnSites {
    const val MOST = 200

    /** What to keep of what the user typed, or null if it is no site. "www." says nothing about the site. */
    fun parse(text: String): String? = hostIn(text)?.removePrefix("www.")?.takeIf { '.' in it }

    /** Whether [host] is one of the [sites] or a part of one, such as "m.example.com" for "example.com". */
    fun block(sites: Set<String>, host: String): Boolean = sites.any { host == it || host.endsWith(".$it") }
}
