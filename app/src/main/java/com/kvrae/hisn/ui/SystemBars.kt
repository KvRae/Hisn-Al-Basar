package com.kvrae.hisn.ui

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

/** Keeps the clock at the top and Android's buttons [below] readable on Hisn's dark ground as well as on white. */
@Composable
fun StatusBarIcons(onDark: Boolean, below: Boolean = onDark) {
    val view = LocalView.current
    val dark = isSystemInDarkTheme()
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).run {
            isAppearanceLightStatusBars = !onDark && !dark
            isAppearanceLightNavigationBars = !below && !dark
        }
    }
}
