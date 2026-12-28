package com.kvrae.faraj.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Pages keep clear of the status bar themselves, because Home paints behind it. */
val ScaffoldInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBars

/** Keeps the clock and battery readable on Faraj's dark ground as well as on white. */
@Composable
fun StatusBarIcons(onDark: Boolean) {
    val view = LocalView.current
    val light = !onDark && !isSystemInDarkTheme()
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = light
    }
}
