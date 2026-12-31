package com.kvrae.hisn.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Light = lightColorScheme(
    primary = Teal, onPrimary = Color.White,
    primaryContainer = TealPale, onPrimaryContainer = Ink,
    secondary = Muted, onSecondary = Color.White,
    secondaryContainer = TealPale, onSecondaryContainer = Ink,
    tertiary = Dawn, onTertiary = Ink,
    background = Color.White, onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceVariant = Mist, onSurfaceVariant = Muted,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Mist, surfaceContainer = Mist,
    surfaceContainerHigh = Color.White, surfaceContainerHighest = Mist,
    outline = Color(0xFF6D8386), outlineVariant = Line,
    error = Ember, onError = Color.White, errorContainer = EmberPale, onErrorContainer = Ink,
)

private val Dark = darkColorScheme(
    primary = TealBright, onPrimary = Night,
    primaryContainer = DeepLight, onPrimaryContainer = NightInk,
    secondary = NightMuted, onSecondary = Night,
    secondaryContainer = DeepLight, onSecondaryContainer = NightInk,
    tertiary = Dawn, onTertiary = Ink,
    background = Night, onBackground = NightInk,
    surface = Night, onSurface = NightInk,
    surfaceVariant = NightRaised, onSurfaceVariant = NightMuted,
    surfaceContainerLowest = Night, surfaceContainerLow = NightRaised, surfaceContainer = NightRaised,
    surfaceContainerHigh = NightRaised, surfaceContainerHighest = DeepLight,
    outline = Color(0xFF7F999D), outlineVariant = NightLine,
    error = EmberBright, onError = Night, errorContainer = EmberDeep, onErrorContainer = NightInk,
)

private val Rounded = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Whether it is night in Hisn, for what is painted and not only coloured. */
val LocalNight = staticCompositionLocalOf { false }

@Composable
fun HisnTheme(night: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalNight provides night) {
        MaterialTheme(if (night) Dark else Light, Rounded, HisnTypography, content)
    }
