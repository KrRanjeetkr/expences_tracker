package com.rupeeledger.app.ui.theme

import androidx.compose.ui.graphics.Color

// Core dark-first palette (exact specification)
val BgPrimary = Color(0xFF0D1117)
val CardSurface = Color(0xFF161B22)
val CardSurfaceElevated = Color(0xFF1C2128)
val SubtleBorder = Color(0xFF30363D)

// Semantic accents
val CreditEmerald = Color(0xFF22C55E)
val CreditEmeraldSoft = Color(0x2622C55E)
val DebitCoral = Color(0xFFEF4444)
val DebitCoralSoft = Color(0x26EF4444)

// Payment mode accents
val UpiSky = Color(0xFF38BDF8)
val UpiSkySoft = Color(0x2638BDF8)
val CreditCardPurple = Color(0xFFA855F7)
val CreditCardPurpleSoft = Color(0x26A855F7)
val BankAmber = Color(0xFFF59E0B)
val BankAmberSoft = Color(0x26F59E0B)
val CashSlate = Color(0xFF94A3B8)
val CashSlateSoft = Color(0x2694A3B8)

// Text hierarchy
val TextPrimary = Color(0xFFE6EDF3)
val TextSecondary = Color(0xFF8B949E)
val TextTertiary = Color(0xFF6E7681)

// Category chart palette (high contrast on #161B22)
val ChartPalette = listOf(
    Color(0xFF38BDF8), // Sky
    Color(0xFFA855F7), // Purple
    Color(0xFFEF4444), // Coral
    Color(0xFFF59E0B), // Amber
    Color(0xFF22C55E), // Emerald
    Color(0xFFEC4899), // Pink
    Color(0xFF14B8A6), // Teal
    Color(0xFF6366F1), // Indigo
    Color(0xFFF97316), // Orange
    Color(0xFF84CC16)  // Lime
)
