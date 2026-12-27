package com.kvrae.faraj.sites

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsAnswererTest {
    private val rules = Rules(BlockList(longArrayOf(BlockList.hash("bad.com"))))
    private val asked = mutableListOf<String>()
    private val lookups = mutableListOf<Boolean>()

    private fun answer(host: String, type: Int = TYPE_A, upstream: (DnsQuery) -> ByteArray?): ByteArray {
        var reply: ByteArray? = null
        val resolver = Resolver { bytes, done ->
            val query = DnsQuery.parse(bytes)!!
            asked += query.host
            done(upstream(query))
        }
        DnsAnswerer(rules, resolver) { lookups += it }
            .answer(DnsQuery.parse(query(host, type))!!) { reply = it }
        return reply!!
    }

    private fun code(reply: ByteArray) = reply[3].toInt() and 0x0F

    @Test fun blockedSitesAreNeverLookedUp() {
        assertEquals(3, code(answer("www.bad.com") { null }))
        assertTrue(asked.isEmpty())
    }

    @Test fun allowedAnswersPassThrough() {
        val upstream = ByteArray(20) { it.toByte() }
        assertArrayEquals(upstream, answer("example.com") { upstream })
        assertEquals(listOf(true), lookups)
    }

    @Test fun failedLookupsAreReported() {
        assertEquals(2, code(answer("example.com") { null }))
        assertEquals(listOf(false), lookups)
    }

    @Test fun youtubeGetsTheRestrictedAddress() {
        val address = byteArrayOf(1, 2, 3, 4)
        val reply = answer("www.youtube.com") { it.replyWith(listOf(address), 60) }
        assertEquals(listOf("restrictmoderate.youtube.com"), asked)
        assertArrayEquals(address, addressesIn(reply, TYPE_A).single())
        assertEquals(0, code(answer("www.youtube.com", type = 65) { null }))
        assertEquals(1, asked.size)
    }
}
