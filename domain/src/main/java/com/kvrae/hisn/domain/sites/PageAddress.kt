package com.kvrae.hisn.domain.sites

/**
 * Tells the address of the page that is open from addresses that are only mentioned. A browser writes it beside the page,
 * not in it, so the results of a search or a chat about a site don't count. Call for each part of the screen.
 */
class PageAddress(private val isBlocked: (host: String) -> Boolean) {
    private var hasBlockedAddress = false
    private var hasPage = false

    /** A page of a blocked site is open. */
    val isOfBlockedSite get() = hasBlockedAddress && hasPage

    fun sawPage() {
        hasPage = true
    }

    /** [text] stands beside the page, if there is one. */
    fun sawBesidePage(text: CharSequence) {
        if (hasBlockedAddress || text.length > LONGEST) return
        hasBlockedAddress = hostIn(text.toString())?.let(isBlocked) == true
    }

    private companion object {
        const val LONGEST = 2_000
    }
}
