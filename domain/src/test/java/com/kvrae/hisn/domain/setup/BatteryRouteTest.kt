package com.kvrae.hisn.domain.setup

import org.junit.Assert.assertEquals
import org.junit.Test

class BatteryRouteTest {
    private fun route(xiaomi: Boolean = false, samsung: Boolean = false, closed: Boolean = false, version: Int = 34) =
        BatteryRoute.of(xiaomi, samsung, closed, version)

    @Test
    fun `Xiaomi has a page of its own`() = assertEquals(BatteryRoute.XIAOMI_PAGE, route(xiaomi = true))

    @Test
    fun `Samsung goes by the info page`() = assertEquals(BatteryRoute.APP_INFO, route(samsung = true, version = 33))

    @Test
    fun `Samsung goes by the list while the strong lock closes the info page`() {
        assertEquals(BatteryRoute.APP_PAGES, route(samsung = true, closed = true))
        assertEquals(BatteryRoute.OLD_LIST, route(samsung = true, closed = true, version = 33))
    }

    @Test
    fun `other phones go by the list of their version`() {
        assertEquals(BatteryRoute.OLD_LIST, route(version = 24))
        assertEquals(BatteryRoute.OLD_LIST, route(version = 33))
        assertEquals(BatteryRoute.APP_PAGES, route(version = 34))
    }
}
