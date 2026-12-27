package com.kvrae.faraj.sites

/** Looks up a raw DNS query. Calls back once, with null if that failed. */
fun interface Resolver {
    fun resolve(query: ByteArray, done: (ByteArray?) -> Unit)
}

/** Decides how each DNS query is answered. Host names are not logged. */
class DnsAnswerer(
    private val rules: Rules,
    private val resolver: Resolver,
    private val onLookup: (success: Boolean) -> Unit,
) {
    /** Calls [done] once, possibly on another thread. */
    fun answer(query: DnsQuery, done: (ByteArray) -> Unit) {
        when (val decision = rules.decide(query.host)) {
            Decision.Block -> done(query.reply(NO_SUCH_DOMAIN))
            Decision.Allow -> lookUp(query, query.bytes, done) { it }
            is Decision.SafeVersion ->
                // Other record types could reveal the unfiltered servers.
                if (query.type != TYPE_A && query.type != TYPE_AAAA) done(query.reply(NO_RECORDS))
                else lookUp(query, query.forHost(decision.host), done) {
                    query.replyWith(addressesIn(it, query.type), SAFE_VERSION_TTL)
                }
        }
    }

    private fun lookUp(
        query: DnsQuery,
        bytes: ByteArray,
        done: (ByteArray) -> Unit,
        convert: (ByteArray) -> ByteArray,
    ) = resolver.resolve(bytes) { answer ->
        onLookup(answer != null)
        done(if (answer == null) query.reply(SERVER_FAILURE) else convert(answer))
    }

    private companion object {
        const val NO_RECORDS = 0
        const val SERVER_FAILURE = 2
        const val NO_SUCH_DOMAIN = 3
        const val SAFE_VERSION_TTL = 300
    }
}
