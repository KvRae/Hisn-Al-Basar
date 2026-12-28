package com.kvrae.faraj.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kvrae.faraj.R

/** Drawn for Arabic and Latin together, so both languages look alike. */
private val ReadexPro = FontFamily(
    Font(R.font.readex_pro_regular, FontWeight.Normal),
    Font(R.font.readex_pro_semibold, FontWeight.SemiBold),
)

/** Letters are never spaced apart, because Arabic ones are joined. Lines leave room for vowels. */
private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = ReadexPro, fontWeight = weight,
    fontSize = size.sp, lineHeight = line.sp, letterSpacing = 0.sp,
)

val FarajTypography = Typography(
    displayLarge = style(48, 60, FontWeight.SemiBold),
    displayMedium = style(42, 54, FontWeight.SemiBold),
    displaySmall = style(34, 46, FontWeight.SemiBold),
    headlineLarge = style(30, 42, FontWeight.SemiBold),
    headlineMedium = style(26, 38, FontWeight.SemiBold),
    headlineSmall = style(22, 32, FontWeight.SemiBold),
    titleLarge = style(20, 30, FontWeight.SemiBold),
    titleMedium = style(17, 26, FontWeight.SemiBold),
    titleSmall = style(16, 24, FontWeight.SemiBold),
    bodyLarge = style(16, 26),
    bodyMedium = style(15, 24),
    bodySmall = style(14, 22),
    labelLarge = style(16, 24, FontWeight.SemiBold),
    labelMedium = style(14, 20, FontWeight.SemiBold),
    labelSmall = style(13, 18, FontWeight.SemiBold),
)
