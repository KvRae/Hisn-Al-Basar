package com.kvrae.hisn.ui.leaving

import com.kvrae.hisn.R
import com.kvrae.hisn.ui.Place

/** Why somebody may want to uninstall Hisn, and what could help instead. [fix] is where to change it. */
enum class Reason(val label: Int, val advice: Int, val fix: Place? = null, val fixLabel: Int = 0) {
    WEAK_MOMENT(R.string.leave_weak, R.string.leave_weak_advice),
    BLOCKS_TOO_MUCH(R.string.leave_blocks, R.string.leave_blocks_advice, Place.STRICTNESS, R.string.sexual_images),
    SLOW(R.string.leave_slow, R.string.leave_slow_advice, Place.PEOPLE, R.string.people),
    BANKING(R.string.leave_bank, R.string.leave_bank_advice, Place.BANKING, R.string.banking),
    NOT_NEEDED(R.string.leave_done, R.string.leave_done_advice),
}
