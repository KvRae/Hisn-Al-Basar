package com.kvrae.hisn.channel

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.Composable
import com.kvrae.hisn.domain.settings.Settings
import kotlinx.coroutines.CoroutineScope

/** The stores get no lock. */
val strongLock: StrongLock = object : StrongLock {
    override fun holds(settings: Settings) = false
    override fun refresh(context: Context) = Unit
    override suspend fun release(context: Context) = Unit
    override fun watch(service: AccessibilityService, scope: CoroutineScope): (AccessibilityEvent) -> Unit = {}
    override val firstChoice = null
    @Composable override fun Entry(settings: Settings) = Unit
    @Composable override fun leaveNote(): String? = null
}
