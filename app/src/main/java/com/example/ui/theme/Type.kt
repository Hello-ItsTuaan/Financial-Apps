package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Clean, lightweight Vietnamese-friendly typography using Inter / Noto Sans.
 * Avoids heavy bold strokes so text remains crisp, airy, and legible in both
 * standard and Elderly modes.
 */
val AppSansFamily = FontFamily(
    Font(R.font.noto_sans, FontWeight.Light),
    Font(R.font.noto_sans, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_semibold, FontWeight.Bold),
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
)

fun financeTypography(largeTextMode: Boolean = false): Typography {
    val bodyBoost = if (largeTextMode) 3 else 0
    val titleBoost = if (largeTextMode) 2 else 0
    val labelBoost = if (largeTextMode) 1 else 0

    return Typography(
        displayLarge = TextStyle(
            fontFamily = AppSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (28 + bodyBoost).sp,
            lineHeight = (36 + bodyBoost).sp,
            letterSpacing = 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = AppSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (21 + bodyBoost).sp,
            lineHeight = (29 + bodyBoost).sp,
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = AppSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18 + titleBoost).sp,
            lineHeight = (25 + titleBoost).sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = AppSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (15 + titleBoost).sp,
            lineHeight = (22 + titleBoost).sp,
            letterSpacing = 0.1.sp
        ),
        titleSmall = TextStyle(
            fontFamily = AppSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (14 + titleBoost).sp,
            lineHeight = (20 + titleBoost).sp,
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = AppSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (15 + bodyBoost).sp,
            lineHeight = (23 + bodyBoost).sp,
            letterSpacing = 0.15.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = AppSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14 + bodyBoost).sp,
            lineHeight = (21 + bodyBoost).sp,
            letterSpacing = 0.15.sp
        ),
        bodySmall = TextStyle(
            fontFamily = AppSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12 + titleBoost).sp,
            lineHeight = (18 + titleBoost).sp,
            letterSpacing = 0.2.sp
        ),
        labelLarge = TextStyle(
            fontFamily = AppSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (14 + labelBoost).sp,
            lineHeight = (20 + labelBoost).sp,
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = AppSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12 + labelBoost).sp,
            lineHeight = (17 + labelBoost).sp,
            letterSpacing = 0.2.sp
        ),
        labelSmall = TextStyle(
            fontFamily = AppSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (11 + labelBoost).sp,
            lineHeight = (15 + labelBoost).sp,
            letterSpacing = 0.2.sp
        ),
    )
}

val FinanceTypography = financeTypography(largeTextMode = false)
