package com.kvrae.hisn.domain.setup

/** What the phone's own settings say about Hisn right now. Null: this phone doesn't tell. */
data class PhoneSettings(
    val accessibility: Boolean, val notifications: Boolean, val autostart: Boolean?, val battery: Boolean,
) {
    /** The user has to say whether they did [step], because nobody else can. */
    fun needsWord(step: SetupStep) = step == SetupStep.AUTOSTART && autostart == null

    /** What the user [confirmed] counts only where the phone doesn't tell: they may have changed it since. */
    fun startsWithPhone(confirmed: Set<String>) = autostart ?: (SetupStep.AUTOSTART.name in confirmed)
}
