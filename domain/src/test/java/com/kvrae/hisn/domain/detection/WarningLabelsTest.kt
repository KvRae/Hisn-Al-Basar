package com.kvrae.hisn.domain.detection

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WarningLabelsTest {
    private val labels = WarningLabels { it == "bad.com" || it.endsWith(".bad.com") }

    private fun assertWarns(vararg texts: String) = texts.forEach { assertTrue(it, labels.matches(it)) }
    private fun assertIgnores(vararg texts: String) = texts.forEach { assertFalse(it, labels.matches(it)) }

    @Test fun labelsWarn() = assertWarns("NSFW", " nsfw ", "NSFW • r/pics", "18+", "+18", "١٨+", "PornHub - Home")

    @Test fun addressesOfAdultSitesWarn() =
        assertWarns("bad.com", "https://www.bad.com/video?id=1", "m.bad.com/a")

    @Test fun ordinaryTextIsIgnored() = assertIgnores(
        "", "18", "Aged 18+ only applies to drivers", "good.com", "Sussex", "version 1.0", "bad.com is blocked", "حصن"
    )

    @Test fun longTextsMayMentionTheWords() = assertIgnores(
        "A study asked how posts that are marked as NSFW change what young people think of pornhub and other sites."
    )
}
