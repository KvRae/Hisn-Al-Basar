package com.kvrae.hisn.ui.licences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LicencesTest {
    private val folders = listOf("src/main/assets/licenses", "../sites/src/main/assets/licenses").map(::File)

    private fun text(file: String) = folders.map { File(it, "$file.txt") }.first { it.exists() }.readText()

    @Test fun everyLicenceHasItsFullText() {
        for (credit in Credit.entries) for (licence in credit.licences) {
            assertTrue("${credit.title}: ${licence.file}", paragraphs(text(licence.file)).size > 3)
        }
    }

    @Test fun everyTextCanBeRead() {
        val shown = Credit.entries.flatMap { it.licences }.map { "${it.file}.txt" }.toSet()
        assertEquals(folders.flatMap { it.list().orEmpty().toList() }.toSet(), shown)
    }

    @Test fun losesNoWords() {
        val spaces = Regex("\\s+")
        for (file in Credit.entries.flatMap { it.licences }.map { it.file }.distinct()) {
            assertEquals(text(file).trim().split(spaces), paragraphs(text(file)).joinToString(" ").trim().split(spaces))
        }
    }

    /** Each paragraph is laid out in one go, while the user scrolls. */
    @Test fun noParagraphIsTooLongToDraw() {
        for (file in Credit.entries.flatMap { it.licences }.map { it.file }.distinct()) {
            val longest = paragraphs(text(file)).maxOf { it.length }
            assertTrue("$file: $longest", longest < 4_000)
        }
    }

    /** The notices come from the library itself, so they have to be renewed together with it. */
    @Test fun theNoticesBelongToTheLiteRtInUse() {
        val version = Regex("litert = \"(.+)\"").find(File("../gradle/libs.versions.toml").readText())!!.groupValues[1]
        assertTrue(version, "`THIRD_PARTY_NOTICE.txt` of LiteRT $version" in File("../THIRD_PARTY_NOTICES.md").readText())
    }
}
