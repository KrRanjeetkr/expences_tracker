package com.rupeeledger.app.kharcha.data

import com.rupeeledger.app.kharcha.model.KharchaCategory
import com.rupeeledger.app.kharcha.model.KharchaPaymentMethod
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.TxType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** The numbers behind the evening "today's spending" notification. */
object DailySummary {

    data class Summary(
        val day: LocalDate,
        val spentToday: Double,
        val paymentsToday: Int,
        val receivedToday: Double,
        val topCategoryId: String?,
        val topCategoryAmount: Double,
        val creditCardToday: Double,
        val monthSpent: Double,
        val monthIncome: Double
    ) {
        val month: YearMonth get() = YearMonth.from(day)
        /** Share of this month's income already spent, or null when no income is recorded. */
        val monthPercentOfIncome: Int? get() = if (monthIncome <= 0.0) null else ((monthSpent / monthIncome) * 100).toInt()
    }

    fun compute(transactions: List<KharchaTransaction>, day: LocalDate, zoneId: ZoneId): Summary {
        fun dateOf(tx: KharchaTransaction) = Instant.ofEpochMilli(tx.timestampMillis).atZone(zoneId).toLocalDate()
        val month = YearMonth.from(day)
        val today = transactions.filter { dateOf(it) == day }
        val todayExpenses = today.filter { it.type == TxType.EXPENSE }
        val top = todayExpenses.groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .maxByOrNull { it.value }
        val inMonth = transactions.filter { YearMonth.from(dateOf(it)) == month }
        return Summary(
            day = day,
            spentToday = todayExpenses.sumOf { it.amount },
            paymentsToday = todayExpenses.size,
            receivedToday = today.filter { it.type == TxType.INCOME }.sumOf { it.amount },
            topCategoryId = top?.key,
            topCategoryAmount = top?.value ?: 0.0,
            creditCardToday = todayExpenses.filter { it.paymentMethod == KharchaPaymentMethod.CREDIT_CARD }.sumOf { it.amount },
            monthSpent = inMonth.filter { it.type == TxType.EXPENSE }.sumOf { it.amount },
            monthIncome = inMonth.filter { it.type == TxType.INCOME }.sumOf { it.amount }
        )
    }

    fun categoryLabel(id: String?): String =
        if (id == null) "Other" else KharchaCategory.fromId(id).displayName
}
