package com.kvrae.faraj.data.detection

import com.kvrae.faraj.domain.detection.Region
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FrameFingerprintChangeTest {
    private val blank = screen()

    /** White, with a black rectangle covering [columns] and [rows]. */
    private fun screen(columns: IntRange = IntRange.EMPTY, rows: IntRange = IntRange.EMPTY) =
        FrameFingerprint(45, 100, IntArray(45 * 100) { i ->
            if (i % 45 in columns && i / 45 in rows) 0 else 0xFFFFFF
        })

    @Test fun blinkingCursorIsNotAChange() = assertNull(change(screen(41..42, 44..52)))

    @Test fun thinLineIsNotAChange() = assertNull(change(screen(0..44, 10..11)))

    @Test fun smallPictureIsAChange() =
        assertEquals(Region(656, 704, 704, 752), change(screen(41..43, 44..46)))

    @Test fun slowFadeAddsUpToAChange() {
        var seen = grey(100)
        val changes = (101..120).map { level ->
            val now = grey(level)
            val change = now.changedArea(seen, 720, 1600)
            seen = now.keepingUnchanged(seen)
            change
        }
        assertEquals(2, changes.count { it != null })
    }

    private fun change(now: FrameFingerprint) = now.changedArea(blank, 720, 1600)

    private fun grey(level: Int) = FrameFingerprint(45, 100, IntArray(45 * 100) { level * 0x010101 })
}
