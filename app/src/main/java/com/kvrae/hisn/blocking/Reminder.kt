package com.kvrae.hisn.blocking

import com.kvrae.hisn.R

/** What the cover says after a detection: an ayah, and in our own [words] what it asks of us now. Only one shows the [steps]. */
enum class Reminder(val verse: Int, val source: Int, val words: Int, val steps: List<Int> = emptyList()) {
    /** The ayah the app is built on (24:30). */
    GAZE(R.string.verse, R.string.verse_source, R.string.reminder_gaze_words),
    SEES(R.string.reminder_sees, R.string.reminder_sees_source, R.string.reminder_sees_words),
    FACE(R.string.reminder_face, R.string.reminder_face_source, R.string.reminder_face_words),
    PROVISION(R.string.reminder_provision, R.string.reminder_provision_source, R.string.reminder_provision_words),

    /** Where one look can lead, from the first step to the last. */
    STEPS(
        R.string.reminder_steps, R.string.reminder_steps_source, R.string.reminder_steps_words,
        listOf(R.string.step_look, R.string.step_small, R.string.step_strong, R.string.step_regret)
    );

    companion object {
        private var last: Reminder? = null

        /** Another one than the last time, because words that are always the same are no longer read. */
        fun next(): Reminder = entries.filter { it != last }.random().also { last = it }
    }
}
