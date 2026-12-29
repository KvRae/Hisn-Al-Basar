package com.kvrae.hisn.sites

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SitesTest {
    private val list = BlockList.read(File("src/main/assets/blocklist.bin").inputStream())
    private val rules = Rules(list)

    @Test fun blocksAdultSitesAndSubdomains() {
        // From the source list, without any keyword: proves Kotlin and Python hash alike.
        for (host in listOf("0310love.com", "cdn.img.0310love.com", "102model.com", "a.xxx"))
            assertEquals(host, Decision.Block, rules.decide(host))
    }

    @Test fun allowsOrdinarySites() {
        for (host in listOf(
            "example.com", "essex.gov.uk", "mail.google.com", "reddit.com", "i.redd.it", "instagram.com",
            "web.whatsapp.com", "en.wikipedia.org", "x.com", "github.com", "play.googleapis.com",
            "islamqa.info", "quran.com", "aljazeera.net", "bbc.co.uk", "blogspot.com", "com",
        )) assertEquals(host, Decision.Allow, rules.decide(host))
    }

    @Test fun forcesSafeVersionsAndStopsOtherResolvers() {
        assertEquals(Decision.SafeVersion("restrictmoderate.youtube.com"), rules.decide("www.youtube.com"))
        for (host in listOf("www.google.com", "www.google.tn", "www.google.com.sa", "www.google.co.uk"))
            assertEquals(host, Decision.SafeVersion("forcesafesearch.google.com"), rules.decide(host))
        assertEquals(Decision.SafeVersion("strict.bing.com"), rules.decide("www.bing.com"))
        for (host in listOf("mail.google.com", "www.google.example.com", "accounts.google.com"))
            assertEquals(host, Decision.Allow, rules.decide(host))
        assertEquals(Decision.Block, rules.decide("chrome.cloudflare-dns.com"))
        assertEquals(Decision.Block, rules.decide("use-application-dns.net"))
    }

    @Test fun parsesQueryIgnoringCase() {
        val q = DnsQuery.parse(query("WwW.Example.com", TYPE_AAAA))!!
        assertEquals("www.example.com", q.host)
        assertEquals(TYPE_AAAA, q.type)
    }

    @Test fun rejectsBrokenQueries() {
        val good = query("example.com")
        for (size in 0 until good.size) assertNull(DnsQuery.parse(good.copyOf(size)))
        assertNull(DnsQuery.parse(good.clone().also { it[2] = 0x81.toByte() })) // a response
    }

    @Test fun refusalKeepsIdAndQuestion() {
        val bytes = query("bad.com")
        val reply = DnsQuery.parse(bytes)!!.reply(3)
        assertEquals(0x1234, reply.u16(0))
        assertEquals(0x8183, reply.u16(2))
        assertArrayEquals(bytes.copyOfRange(12, bytes.size), reply.copyOfRange(12, reply.size))
    }

    @Test fun safeVersionRoundTrip() {
        val q = DnsQuery.parse(query("www.youtube.com"))!!
        val rewritten = DnsQuery.parse(q.forHost("restrictmoderate.youtube.com"))!!
        assertEquals("restrictmoderate.youtube.com", rewritten.host)
        assertEquals(TYPE_A, rewritten.type)
        val address = byteArrayOf(216.toByte(), 239.toByte(), 38, 119)
        val found = addressesIn(q.replyWith(listOf(address), 300), TYPE_A)
        assertEquals(1, found.size)
        assertArrayEquals(address, found[0])
        assertTrue(addressesIn(byteArrayOf(1, 2, 3), TYPE_A).isEmpty())
    }

    @Test fun packetRoundTrip() {
        val sent = UdpPacket(byteArrayOf(10, 0, 0, 1), byteArrayOf(8, 8, 8, 8), 40000, 53, byteArrayOf(1, 2, 3))
        val bytes = sent.toBytes()
        assertEquals(0, UdpPacket.checksum(bytes, 20).toInt())
        val back = UdpPacket.parse(bytes + ByteArray(10), bytes.size)!!.replyWith(byteArrayOf(9))
        assertArrayEquals(sent.target, back.source)
        assertEquals(53, back.sourcePort)
        assertEquals(40000, back.targetPort)
        assertNull(UdpPacket.parse(bytes, bytes.size - 1))
        assertFalse(UdpPacket.parse(bytes.clone().also { it[9] = 6 }, bytes.size) != null) // TCP
    }
}
