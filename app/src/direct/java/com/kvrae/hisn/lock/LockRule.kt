package com.kvrae.hisn.lock

import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.domain.waiting.Choice

/** What has to happen so that Android and Hisn agree again. */
enum class LockStep { NONE, REMOVE_ADMIN, FORGET_CHOICE }

/** How protection is turned off from the page that explains the lock. */
enum class WayOut { PRAYERS, QUESTION, WAITING }

/** When the strong lock is on. There is always a way out: it ends with protection. */
object LockRule {
    /** Protection has to be turned off first. */
    fun holds(settings: Settings) = settings.strongLock && settings.active

    /** Only when the user chose the lock here and also answered Android's question. */
    fun guards(settings: Settings, isAdmin: Boolean) = holds(settings) && isAdmin

    /** An admin nobody chose here would only stand in the way, and a lock without one holds nothing. */
    fun next(settings: Settings, isAdmin: Boolean) = when {
        isAdmin && !settings.strongLock -> LockStep.REMOVE_ADMIN
        !isAdmin && settings.strongLock -> LockStep.FORGET_CHOICE
        else -> LockStep.NONE
    }

    /** The next step for somebody who is [stopping] protection. The same steps as on Home, never fewer or more. */
    fun wayOut(settings: Settings, stopping: Boolean) = when {
        !stopping -> null
        settings.waiting.any { it.choice == Choice.PROTECTION } -> WayOut.WAITING
        settings.waitHours == 0 -> WayOut.PRAYERS
        else -> WayOut.QUESTION
    }
}
