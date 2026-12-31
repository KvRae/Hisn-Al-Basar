package com.kvrae.hisn.domain.sites

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageAddressTest {
    private fun address() = PageAddress { it == "bad.com" }

    @Test fun anOpenPageOfABlockedSiteCounts() {
        assertTrue(address().apply { sawBesidePage("bad.com/video?id=1"); sawPage() }.isOfBlockedSite)
        assertTrue("in any order", address().apply { sawPage(); sawBesidePage("bad.com"); sawBesidePage("Menu") }.isOfBlockedSite)
    }

    @Test fun anAddressWithoutAPageIsOnlyMentioned() =
        assertFalse(address().apply { sawBesidePage("bad.com") }.isOfBlockedSite)

    @Test fun otherPagesStayOpen() =
        assertFalse(address().apply { sawPage(); sawBesidePage("good.com"); sawBesidePage("bad.com is closed") }.isOfBlockedSite)
}
