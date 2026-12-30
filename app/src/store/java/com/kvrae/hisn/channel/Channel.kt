package com.kvrae.hisn.channel

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kvrae.hisn.R
import com.kvrae.hisn.domain.settings.Settings
import com.kvrae.hisn.ui.common.Point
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

/** In the build for the stores, only the user can switch it back on. */
val selfRestart: SelfRestart = object : SelfRestart {
    override fun isAllowed(context: Context) = false
    override fun switchOn(context: Context) = false
    override fun switchOff(context: Context) = Unit
    @Composable override fun Explanation() = Point(stringResource(R.string.break_manual), good = false)
}

/** None: the stores have their own rules about asking for money. */
val SUPPORT_ADDRESS: String? = null

/** None: the stores bring new versions themselves, and forbid any other way. */
val DOWNLOAD_ADDRESS: String? = null
