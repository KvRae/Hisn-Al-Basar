package com.kvrae.hisn.restart

import org.junit.Assert.assertEquals
import org.junit.Test

class ServiceListTest {
    private val ours = "hisn/hisn.Service"
    private val isOurs = { name: String -> name == ours || name == "hisn/.Service" }

    @Test fun keepsTheServicesOfOtherApps() {
        assertEquals("reader/.A:keys/.B:$ours", ServiceList("reader/.A:keys/.B").with(ours, isOurs))
        assertEquals("reader/.A:keys/.B", ServiceList("reader/.A:hisn/.Service:keys/.B").without(isOurs))
    }

    @Test fun neverListsUsTwice() {
        assertEquals(ours, ServiceList(ours).with(ours, isOurs))
        assertEquals(ours, ServiceList("hisn/.Service").with(ours, isOurs))
    }

    @Test fun startsFromAnEmptyList() {
        for (text in listOf(null, "", "null")) {
            assertEquals(ours, ServiceList(text).with(ours, isOurs))
            assertEquals("", ServiceList(text).without(isOurs))
        }
    }
}
