package com.kvrae.faraj.data.detection

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameFingerprintChangeTest {
    private val blank = screen()

    /** White, with a black rectangle covering [columns] and [rows]. */
    private fun screen(columns: IntRange = IntRange.EMPTY, rows: IntRange = IntRange.EMPTY) =
        FrameFingerprint(45, 100, IntArray(45 * 100) { i ->
            if (i % 45 in columns && i / 45 in rows) 0 else 0xFFFFFF
        })

    @Test fun blinkingCursorIsNotAChange() = assertTrue(screen(41..42, 44..52).looksLike(blank))

    @Test fun thinLineIsNotAChange() = assertTrue(screen(0..44, 10..11).looksLike(blank))

    @Test fun smallPictureIsAChange() = assertFalse(screen(41..43, 44..46).looksLike(blank))
}
