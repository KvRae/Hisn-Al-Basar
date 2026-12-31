package com.kvrae.hisn.domain.setup

/**
 * From Android 13 on, an app that was installed from a file can't be switched on as an accessibility service until the
 * user unlocks that on its info page. Android offers the unlocking only after it has refused once, and tells no app
 * whether it has been done, so this goes by what the user has tried.
 */
enum class Unlocking {
    /** The first try will be refused. */
    EXPECT_REFUSAL,

    /** It was refused, and can be unlocked now. */
    UNLOCK,

    /** It should be unlocked. */
    TRY_AGAIN;

    companion object {
        /**
         * Null if nothing stands in the way. [cameBack]: from the accessibility settings, without success.
         * [sawAppInfo]: went to the info page after that.
         */
        fun next(isFromFile: Boolean, cameBack: Boolean, sawAppInfo: Boolean): Unlocking? = when {
            !isFromFile -> null
            !cameBack -> EXPECT_REFUSAL
            !sawAppInfo -> UNLOCK
            else -> TRY_AGAIN
        }
    }
}
