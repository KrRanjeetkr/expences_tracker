package com.rupeeledger.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Typography matching Kharcha BUILD_SPEC.md §3.3.
 * Uses FontFamily.SansSerif cleanly out of the box (no missing font crash);
 * drop Space Grotesk / Inter TTFs into res/font/ anytime to swap directly.
 */
val DisplayFont = FontFamily.SansSerif
val BodyFont = FontFamily.SansSerif

val KharchaTypography = Typography(
    displayLarge = TextStyle( // displayXL: 52/700 Add-expense amount
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 52.sp,
        lineHeight = 56.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum",
        color = KharchaColors.Ink
    ),
    displayMedium = TextStyle( // displayL: 40/700 Home spent, Welcome headline
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum",
        color = KharchaColors.Ink
    ),
    displaySmall = TextStyle( // displayM: 36/700 Budgets left
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.7).sp,
        fontFeatureSettings = "tnum",
        color = KharchaColors.Ink
    ),
    headlineMedium = TextStyle( // screenTitle: 28/700
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.56).sp,
        color = KharchaColors.Ink
    ),
    headlineSmall = TextStyle( // 24/700 gauge value
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        fontFeatureSettings = "tnum",
        color = KharchaColors.Ink
    ),
    titleLarge = TextStyle( // 18/600-700 greeting / donut center
        fontFamily = DisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum",
        color = KharchaColors.Ink
    ),
    titleMedium = TextStyle( // headerTitle: 17/600
        fontFamily = BodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        color = KharchaColors.Ink
    ),
    titleSmall = TextStyle( // cardTitle: 16/600
        fontFamily = BodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        color = KharchaColors.Ink
    ),
    bodyLarge = TextStyle( // rowTitle: 15/600
        fontFamily = BodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = KharchaColors.Ink
    ),
    bodyMedium = TextStyle( // body: 14/400-600
        fontFamily = BodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        color = KharchaColors.Ink
    ),
    bodySmall = TextStyle( // meta: 13/400
        fontFamily = BodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        color = KharchaColors.TextMuted
    ),
    // No colour here on purpose: Material uses labelLarge for Button / Chip / Snackbar labels, and a
    // colour in the style overrides the component's contentColor (white-on-green became grey).
    labelLarge = TextStyle( // caption: 12/500
        fontFamily = BodyFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle( // micro: 11/500-700
        fontFamily = BodyFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = KharchaColors.TextMuted
    ),
    labelSmall = TextStyle( // switcherLabel: 10/600
        fontFamily = BodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        color = KharchaColors.TextMuted
    )
)
