package com.rupeeledger.app.domain.usecase

import java.util.Locale

/**
 * Tolerant amount matching for free-text search boxes.
 *
 * A raw [amount].toString() check is brittle: it leaks a trailing ".0" (so "2500" misses 2500.0
 * only partially and the UI shows "2500.0"), it never matches grouped input like "2,500", and it
 * is inconsistent about decimals ("450.5" vs "450.50"). This normalises the query (drops ₹, "Rs",
 * "INR", commas and spaces) and compares it against several canonical string forms of the amount.
 */
object AmountSearch {

    private val NUMERIC = Regex("\\d+(?:\\.\\d*)?")

    fun matches(amount: Double, rawQuery: String): Boolean {
        val q = normalize(rawQuery)
        // Only treat digit-led queries as amount searches, so text like "swiggy" never matches here.
        if (q.isEmpty() || !NUMERIC.matches(q)) return false

        val forms = buildSet {
            add(amount.toString())                              // 2500.5
            add(String.format(Locale.US, "%.2f", amount))       // 2500.50
            if (amount % 1.0 == 0.0) add(amount.toLong().toString()) // 2500
        }
        return forms.any { it.contains(q) }
    }

    private fun normalize(rawQuery: String): String =
        rawQuery.lowercase()
            .replace("inr", "")
            .replace("rs.", "")
            .replace("rs", "")
            .replace("₹", "")
            .replace(",", "")
            .replace(" ", "")
            .trim()
}
