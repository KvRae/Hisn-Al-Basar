package com.kvrae.faraj.sites

sealed interface Decision {
    data object Allow : Decision
    data object Block : Decision
    /** Answer with the addresses of [host], the provider's own filtered version. */
    data class SafeVersion(val host: String) : Decision
}

/** Google and Bing SafeSearch are already enforced by the upstream resolver. */
class Rules(private val blockList: BlockList) {

    fun decide(host: String): Decision {
        SAFE_VERSIONS[host]?.let { return Decision.SafeVersion(it) }
        if (ENCRYPTED_DNS.any { host == it || host.endsWith(".$it") }) return Decision.Block
        return if (blockList.blocks(host)) Decision.Block else Decision.Allow
    }

    private companion object {
        const val YOUTUBE = "restrictmoderate.youtube.com"
        const val DUCKDUCKGO = "safe.duckduckgo.com"
        const val YANDEX = "familysearch.yandex.ru"

        val SAFE_VERSIONS = mapOf(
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
