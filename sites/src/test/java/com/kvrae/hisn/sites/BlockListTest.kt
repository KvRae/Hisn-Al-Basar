package com.kvrae.hisn.sites

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BlockListTest {
    private val list = BlockList.read(File("src/main/assets/blocklist.bin").inputStream())

    @Test fun blocksAdultSitesAndSubdomains() {
        // From the source list, without any keyword: proves Kotlin and Python hash alike.
        for (host in listOf("0310love.com", "cdn.img.0310love.com", "102model.com", "a.xxx"))
            assertTrue(host, list.blocks(host))
    }

    @Test fun allowsOrdinarySites() {
        for (host in listOf(
            "example.com", "essex.gov.uk", "mail.google.com", "reddit.com", "i.redd.it", "instagram.com",
            "web.whatsapp.com", "en.wikipedia.org", "x.com", "github.com", "play.googleapis.com",
            "islamqa.info", "quran.com", "aljazeera.net", "bbc.co.uk", "blogspot.com", "com",
        )) assertFalse(host, list.blocks(host))
    }
}
