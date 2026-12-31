package com.kvrae.hisn.domain.setup

/** Which of the phone's pages leads to running without limits. Every brand has its own. */
enum class BatteryRoute {
    /** Xiaomi's page about this app alone. */
    XIAOMI_PAGE,

    /** The app's info page. On a Samsung, the list of all apps is hard to find one's way in. */
    APP_INFO,

    /** Android's list since version 14: every app in it has a page. */
    APP_PAGES,

    /** Android's older list: it hides most apps at first, and asks in a small window. */
    OLD_LIST;

    companion object {
        /** [appInfoIsClosed]: the strong lock leads straight out of the app's info page. */
        fun of(hasXiaomiPage: Boolean, isSamsung: Boolean, appInfoIsClosed: Boolean, androidVersion: Int) = when {
            hasXiaomiPage -> XIAOMI_PAGE
            isSamsung && !appInfoIsClosed -> APP_INFO
            androidVersion >= ANDROID_14 -> APP_PAGES
            else -> OLD_LIST
        }

        private const val ANDROID_14 = 34
    }
}
