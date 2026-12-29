package com.kvrae.hisn.sites

sealed interface Decision {
    data object Allow : Decision
    data object Block : Decision
    /** Answer with the addresses of [host], the provider's own filtered version. */
    data class SafeVersion(val host: String) : Decision
}

/** What each site name is answered with. Everything is decided on the phone. */
class Rules(private val blockList: BlockList) {

    fun decide(host: String): Decision {
        SAFE_VERSIONS[host]?.let { return Decision.SafeVersion(it) }
        if (GOOGLE_SEARCH.matches(host)) return Decision.SafeVersion("forcesafesearch.google.com")
        if (ENCRYPTED_DNS.any { host == it || host.endsWith(".$it") }) return Decision.Block
        return if (blockList.blocks(host)) Decision.Block else Decision.Allow
    }

    private companion object {
        const val YOUTUBE = "restrictmoderate.youtube.com"
        const val DUCKDUCKGO = "safe.duckduckgo.com"
        const val YANDEX = "familysearch.yandex.ru"

        /** Google has a search page for each country, such as www.google.tn and www.google.com.sa. */
        val GOOGLE_SEARCH = Regex("""www\.google\.(com|[a-z]{2}|com?\.[a-z]{2})""")

        val SAFE_VERSIONS = mapOf(
            "www.bing.com" to "strict.bing.com",
            "www.youtube.com" to YOUTUBE,
            "m.youtube.com" to YOUTUBE,
            "youtubei.googleapis.com" to YOUTUBE,
            "youtube.googleapis.com" to YOUTUBE,
            "www.youtube-nocookie.com" to YOUTUBE,
            "duckduckgo.com" to DUCKDUCKGO,
            "www.duckduckgo.com" to DUCKDUCKGO,
            "start.duckduckgo.com" to DUCKDUCKGO,
            "search.brave.com" to "forcesafe.search.brave.com",
            "yandex.com" to YANDEX,
            "www.yandex.com" to YANDEX,
            "yandex.ru" to YANDEX,
            "www.yandex.ru" to YANDEX,
            "ya.ru" to YANDEX,
        )

        /** Browsers could use these to get around the filter. The last one is Firefox's off switch. */
        val ENCRYPTED_DNS = listOf(
            "dns.google", "cloudflare-dns.com", "one.one.one.one", "quad9.net", "doh.opendns.com",
            "dns.nextdns.io", "adguard-dns.com", "dns.adguard.com", "doh.cleanbrowsing.org",
            "dns.controld.com", "freedns.controld.com", "doh.dns.sb", "dns.mullvad.net",
            "use-application-dns.net",
        )
    }
}
