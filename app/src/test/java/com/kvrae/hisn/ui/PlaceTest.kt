package com.kvrae.hisn.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceTest {
    @Test
    fun `back always leads backwards`() = Place.entries.filter { !it.isTab }.forEach {
        assertTrue("$it", it.isAhead(it.parent))
        assertFalse("$it", it.parent.isAhead(it))
    }

    @Test
    fun `tabs follow their order`() {
        assertTrue(Place.PERMISSIONS.isAhead(Place.ACTIVITY))
        assertFalse(Place.HOME.isAhead(Place.ACTIVITY))
    }
}
