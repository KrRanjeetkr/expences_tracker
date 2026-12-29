package com.rupeeledger.app.kharcha.data

import com.rupeeledger.app.kharcha.model.TxType
import java.text.DecimalFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/**
 * Exact Indian money & date formatting rules from Kharcha BUILD_SPEC.md §7.
 */
object KharchaFormatters {
    const val MINUS_SIGN = "\u2212" // True minus sign U+2212
    private val defaultZone = ZoneId.of("Asia/Kolkata")

    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val dayHeaderFmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    private val monthShortFmt = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
    private val monthYearFmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
    private val fullMonthFmt = DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH)

    /** Indian digit grouping: 124500 -> "1,24,500" */
    fun formatIndianNumber(value: Double, forceDecimals: Boolean = false): String {
        val absVal = abs(value)
        val hasPaise = forceDecimals || abs(absVal - floor(absVal)) >= 0.005
        val intPart = floor(absVal).toLong()
        val intStr = intPart.toString()

        val grouped = if (intStr.length <= 3) {
            intStr
        } else {
            val last3 = intStr.takeLast(3)
            val rest = intStr.dropLast(3)
            val pairs = rest.reversed().chunked(2).joinToString(",").reversed()
            "$pairs,$last3"
        }

        return if (hasPaise) {
            val paise = kotlin.math.round((absVal - intPart) * 100).toInt().coerceIn(0, 99)
            "$grouped.${paise.toString().padStart(2, '0')}"
        } else {
            grouped
        }
    }

    /** "₹38,450", no decimals unless the value has paise. */
    fun formatINR(amount: Double): String {
        val sign = if (amount < -0.004) MINUS_SIGN else ""
        return "${sign}₹${formatIndianNumber(amount)}"
    }

    /** "−₹486" or "+₹85,000" */
    fun formatSigned(amount: Double, type: TxType): String {
        val prefix = if (type == TxType.INCOME) "+" else MINUS_SIGN
        return "$prefix₹${formatIndianNumber(abs(amount))}"
    }

    /** Signed net day total: "−₹798" or "+₹85,000" */
    fun formatSignedNet(netAmount: Double): String {
        return when {
            netAmount > 0.004 -> "+₹${formatIndianNumber(netAmount)}"
            netAmount < -0.004 -> "${MINUS_SIGN}₹${formatIndianNumber(abs(netAmount))}"
            else -> "₹0"
        }
    }

    /**
     * Compact chart label (§7):
     * < 1,000 -> "₹798", < 1L -> "₹38.4k", < 1Cr -> "₹1.2L", else "₹2.5Cr"
     */
    fun formatCompact(amount: Double, includeSymbol: Boolean = true): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) MINUS_SIGN else ""
        val sym = if (includeSymbol) "₹" else ""
        val body = when {
            absVal < 1_000 -> "${absVal.toInt()}"
            absVal < 1_00_000 -> formatOneDecimalTrimmed(absVal / 1_000.0) + "k"
            absVal < 1_00_00_000 -> formatOneDecimalTrimmed(absVal / 1_00_000.0) + "L"
            else -> formatOneDecimalTrimmed(absVal / 1_00_00_000.0) + "Cr"
        }
        return "$sign$sym$body"
    }

    private fun formatOneDecimalTrimmed(value: Double): String {
        val rounded = floor(value * 10.0) / 10.0
        val df = DecimalFormat("0.#")
        return df.format(rounded)
    }

    /** Amount string formatter while typing on the custom keypad (e.g., "1250.5" -> "1,250.5"). */
    fun formatKeypadDisplay(raw: String): String {
        if (raw.isBlank()) return "0"
        val parts = raw.split(".")
        val intDigits = parts[0].toLongOrNull() ?: 0L
        val intGrouped = formatIndianNumber(intDigits.toDouble(), forceDecimals = false)
        return if (parts.size > 1) "$intGrouped.${parts[1]}" else intGrouped
    }

    /**
     * Custom keypad rules from BUILD_SPEC.md §5.3:
     * - backspace removes last char
     * - "." allowed once and turns "" / "0" into "0."
     * - max 2 decimal places and 9 integer digits
     * - digit over "0" replaces it
     */
    fun applyKeypadKey(current: String, key: String): String {
        return when (key) {
            "DEL" -> if (current.isEmpty()) "" else current.dropLast(1)
            "." -> {
                if (current.contains(".")) current
                else if (current.isEmpty() || current == "0") "0."
                else "$current."
            }
            else -> {
                if (key.length != 1 || !key[0].isDigit()) return current
                if (current.contains(".")) {
                    val dec = current.substringAfter(".")
                    if (dec.length >= 2) current else current + key
                } else {
                    val next = if (current == "0") key else current + key
                    if (next.length > 9) current else next
                }
            }
        }
    }

    fun greetingForTime(time: LocalTime): String = when {
        time.hour < 12 -> "Good morning"
        time.hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }

    fun toLocalDate(millis: Long, zoneId: ZoneId = defaultZone): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()

    fun formatTime(millis: Long, zoneId: ZoneId = defaultZone): String =
        Instant.ofEpochMilli(millis).atZone(zoneId).format(timeFmt)

    fun formatDayHeader(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(dayHeaderFmt)
    }

    fun formatHomeMetaDate(millis: Long, today: LocalDate, zoneId: ZoneId = defaultZone): String {
        val date = toLocalDate(millis, zoneId)
        return when (date) {
            today -> "Today, ${formatTime(millis, zoneId)}"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(dayHeaderFmt)
        }
    }

    fun formatMonthShort(ym: YearMonth): String = ym.format(monthShortFmt)
    fun formatMonthYear(ym: YearMonth): String = ym.format(monthYearFmt)
    fun formatFullMonth(ym: YearMonth): String = ym.format(fullMonthFmt)
    fun formatDayMonth(date: LocalDate): String =
        "${date.dayOfMonth} ${date.format(monthShortFmt)}"
}
