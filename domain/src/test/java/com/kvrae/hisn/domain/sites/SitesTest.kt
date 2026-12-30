package com.kvrae.hisn.domain.sites

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SitesTest {
    @Test fun findsTheHostInAnyAddress() {
        val addresses = listOf(
            "bad.com", " Bad.com ", "https://bad.com", "http://bad.com:8080/a?b=c", "bad.com/video#5", "bad.com?x=1",
            "https://me@bad.com/", "bad.com.", "\u200Ebad.com/a\u200E"
        )
        addresses.forEach { assertEquals(it, "bad.com", hostIn(it)) }
        assertEquals("m.bad.com", hostIn("m.bad.com"))
    }

    @Test fun otherTextIsNoAddress() =
        listOf("", "bad", "bad.com is closed", "Search or type URL", "18+", "1.0", "حصن", "https://", "...").forEach { assertNull(it, hostIn(it)) }

    @Test fun arabicNamesAreTheSameInBothForms() =
        assertEquals(hostIn("https://xn--4gbrim.xn--mgberp4a5d4ar/"), hostIn("موقع.السعودية"))

    @Test fun keepsTheSiteAndNotThePage() {
        assertEquals("bad.com", OwnSites.parse("https://www.bad.com/some/page"))
        assertEquals("m.bad.com", OwnSites.parse("m.bad.com"))
        assertNull(OwnSites.parse("bad"))
        assertNull(OwnSites.parse("www.com"))
    }

    @Test fun blocksTheSiteAndItsPartsOnly() {
        val sites = setOf("bad.com")
        assertTrue(OwnSites.block(sites, "bad.com"))
        assertTrue(OwnSites.block(sites, "m.bad.com"))
        assertFalse(OwnSites.block(sites, "notbad.com"))
        assertFalse(OwnSites.block(sites, "bad.com.good.org"))
        assertFalse(OwnSites.block(emptySet(), "bad.com"))
    }
}
