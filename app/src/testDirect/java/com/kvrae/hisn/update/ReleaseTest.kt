package com.kvrae.hisn.update

import com.kvrae.hisn.domain.settings.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseTest {
    private fun release(version: String, notes: String = "") = Release(version, "", 1, "", notes)

    @Test fun onlyAHigherVersionIsNewer() {
        for (newer in listOf("1.0.3", "1.1.0", "2.0.0", "1.0.10")) assertTrue(newer, release(newer).isNewerThan("1.0.2"))
        for (other in listOf("1.0.2", "1.0.1", "0.9.9", "", "1.1", "2.0.0-beta")) {
            assertFalse(other, release(other).isNewerThan("1.0.2"))
        }
    }

    @Test fun showsWhatIsNewInOneLanguage() {
        val notes = "### العربية\n\n- تحسين.\n\n### English\n\n- An improvement.\n- A fix.\n\n---\n\n* About the files."
        assertEquals("- تحسين.", release("1.0.1", notes).notesIn(Language.ARABIC))
        assertEquals("- An improvement.\n- A fix.", release("1.0.1", notes).notesIn(Language.ENGLISH))
        assertEquals("", release("1.0.1", "Something else").notesIn(Language.ENGLISH))
    }

    @Test fun looksOnceADay() {
        val hour = 3_600_000L
        val now = 1_000 * hour
        assertTrue("never looked", isTimeToLook(0, now))
        assertFalse(isTimeToLook(now - 23 * hour, now))
        assertTrue(isTimeToLook(now - 24 * hour, now))
        assertTrue("the clock was set back", isTimeToLook(now + hour, now))
    }
}
