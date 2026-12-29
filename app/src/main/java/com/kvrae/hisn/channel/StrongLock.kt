package com.kvrae.hisn.channel

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.Composable
import com.kvrae.hisn.domain.settings.Settings
import kotlinx.coroutines.CoroutineScope

/**
 * An optional lock on uninstalling Hisn and on its switches in Android's settings. Google Play forbids one, so
 * only the build for GitHub has it, in src/direct. In the build for the stores, nothing here does anything.
 */
interface StrongLock {
    /** Protection has to be turned off before Hisn can be uninstalled. */
    fun holds(settings: Settings): Boolean

    /** Brings Android's side and ours in line. Call whenever the settings change. */
    fun refresh(context: Context)

    /** Suspends until nothing stands in the way of uninstalling, unless the lock [holds]. */
    suspend fun release(context: Context)

    /** Holds back Android's pages about Hisn as long as [scope] lives. The result wants every event. */
    fun watch(service: AccessibilityService, scope: CoroutineScope): (AccessibilityEvent) -> Unit

    /**
     * Offers the lock before protection starts, because it can't be chosen while protection is on. Null if there is
     * nothing to offer. The page gets the ways back and on; nothing is chosen unless the user does it there.
     */
    val firstChoice: (@Composable (onBack: () -> Unit, onNext: () -> Unit) -> Unit)?

    /** A row that says whether the lock is on, and leads to its page. */
    @Composable fun Entry(settings: Settings)

    /** Why uninstalling starts with turning protection off. */
    @Composable fun leaveNote(): String?
}
