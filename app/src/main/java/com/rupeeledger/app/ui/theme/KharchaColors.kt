package com.rupeeledger.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Exact design tokens from Kharcha BUILD_SPEC.md §3.
 */
object KharchaColors {
    // No pure/near-black anywhere: text is a soft slate, brand fills are a fresh green (#2E7D55).
    val Ink = Color(0xFF344054)          // body & heading text
    val Primary = Color(0xFF2E7D55)      // buttons, hero cards, toggles, FAB, charts
    val Bg = Color(0xFFF2F4F7)
    val Surface = Color(0xFFFFFFFF)
    val TextMuted = Color(0xFF5B6475)
    val Placeholder = Color(0xFF6B7385)
    val Border = Color(0xFFE3E7EE)
    val Divider = Color(0xFFEEF1F5)
    val Axis = Color(0xFFC9D0DC)
    val TrackLight = Color(0xFFE8ECF2)
    val SegmentTrack = Color(0xFFE4E8EE)
    val ToggleOffTrack = Color(0xFFD5DAE3)

    val Accent = Color(0xFFD4F24A)      // Lime accent
    val DarkRaised = Color(0xFF3A8B62)
    val DarkCardAlt = Color(0xFF357F5A)
    val DarkBorderAlt = Color(0xFF4A9670)
    val DarkTrack = Color(0xFF3F8C64)
    val DarkBorder = Color(0xFF4E9A73)
    val OnDarkMuted = Color(0xFFEAF5EE)   // ~4.5:1 on Primary
    val OnDarkSoft = Color(0xFFF3FAF6)

    val ChartNeutral = Color(0xFF8A95A8)
    val ExpenseLine = Color(0xFFE8833A)   // warm orange: expenses next to green income
    val Info = Color(0xFF0284C7)
    val Link = Color(0xFF1D4ED8)
    val Income = Color(0xFF15803D)
    // Debit/expense amounts: a clear red to mirror the green Income used for credits.
    val Expense = Color(0xFFDC2626)
    val IncomeSoft = Color(0xFFDCFCE7)
    val IncomeOnPill = Color(0xFF14532D)
    val DangerBar = Color(0xFFDC2626)
    val DangerText = Color(0xFFB91C1C)
    val DangerBorder = Color(0xFFFCA5A5)

    // ECG pulse panel
    val EcgBg = Color(0xFF2E7D55)
    val EcgGrid = Color(0xFF3A8B62)

    // Calendar heatmap ramp (levels 1..4)
    val Heat1 = Color(0xFFECFCCB)
    val Heat2 = Color(0xFFBEF264)
    val Heat3 = Color(0xFF84CC16)
    val Heat4 = Color(0xFF3F6212)

    // Payment method greys (UPI, Card, Cash, Net banking)
    val PayUpi = Color(0xFF2E7D55)
    val PayCard = Color(0xFF4B5568)
    val PayCreditCard = Color(0xFF8A5CF6)
    val PayCash = Color(0xFF8A95A8)
    val PayNetBanking = Color(0xFFC9D0DC)

    // Category palette: tint, ink, chart
    val FoodTint = Color(0xFFFFEDD5)
    val FoodInk = Color(0xFFC2410C)
    val FoodChart = Color(0xFFEA580C)

    val TransportTint = Color(0xFFDBEAFE)
    val TransportInk = Color(0xFF1D4ED8)
    val TransportChart = Color(0xFF2563EB)

    val ShoppingTint = Color(0xFFEDE9FE)
    val ShoppingInk = Color(0xFF6D28D9)
    val ShoppingChart = Color(0xFF7C3AED)

    val BillsTint = Color(0xFFCCFBF1)
    val BillsInk = Color(0xFF0F766E)
    val BillsChart = Color(0xFF0D9488)

    val FunTint = Color(0xFFFCE7F3)
    val FunInk = Color(0xFFBE185D)
    val FunChart = Color(0xFFDB2777)

    val HealthTint = Color(0xFFFEE2E2)
    val HealthInk = Color(0xFFB91C1C)
    val HealthChart = Color(0xFFDC2626)

    val SalaryTint = Color(0xFFDCFCE7)
    val SalaryInk = Color(0xFF15803D)

    val FreelanceTint = Color(0xFFDBEAFE)
    val FreelanceInk = Color(0xFF1D4ED8)

    val RefundTint = Color(0xFFFFEDD5)
    val RefundInk = Color(0xFFC2410C)
}
