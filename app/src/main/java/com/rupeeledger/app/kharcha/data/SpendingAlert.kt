package com.rupeeledger.app.kharcha.data

import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.TxType
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/**
 * "You've spent more than X% of what you earned this month." Checked after every new payment;
 * a month with no income recorded never alerts (there's nothing to compare against).
 */
object SpendingAlert {

    const val DEFAULT_PERCENT = 70
    val PERCENT_CHOICES = listOf(50, 60, 70, 80, 90, 100)

    data class Status(
        val month: YearMonth,
        val income: Double,
        val spent: Double,
        val thresholdPercent: Int
    ) {
        /** Whole percent of income spent, e.g. 74. */
        val percentSpent: Int get() = if (income <= 0.0) 0 else ((spent / income) * 100).toInt()
        val overIncome: Boolean get() = spent > income
    }

    /**
     * Status for [month] if spending there is above [thresholdPercent] of income, else null.
     * Exactly at the line doesn't count: 70% of ₹10,000 alerts from ₹7,000.01.
     */
    fun check(
        transactions: List<KharchaTransaction>,
        month: YearMonth,
        zoneId: ZoneId,
        thresholdPercent: Int
    ): Status? {
        var income = 0.0
        var spent = 0.0
        for (tx in transactions) {
            if (YearMonth.from(Instant.ofEpochMilli(tx.timestampMillis).atZone(zoneId)) != month) continue
            if (tx.type == TxType.INCOME) income += tx.amount else spent += tx.amount
        }
        if (income <= 0.0) return null
        return if (spent * 100 > income * thresholdPercent) Status(month, income, spent, thresholdPercent) else null
    }

    fun monthOf(tx: KharchaTransaction, zoneId: ZoneId): YearMonth =
        YearMonth.from(Instant.ofEpochMilli(tx.timestampMillis).atZone(zoneId))
}
