package com.rupeeledger.app.kharcha.data

import com.rupeeledger.app.kharcha.model.KharchaPaymentMethod
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.TxType
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/** The numbers behind the "your month" notification sent on the 1st for the month just ended. */
object MonthlySummary {

    data class Summary(
        val month: YearMonth,
        val spent: Double,
        val payments: Int,
        val income: Double,
        /** Up to three biggest categories, largest first: category id to amount. */
        val topCategories: List<Pair<String, Double>>,
        val creditCard: Double,
        val biggest: KharchaTransaction?,
        val previousMonthSpent: Double,
        val budget: Double
    ) {
        val saved: Double get() = income - spent
        /** Share of income kept; null when no income was recorded. */
        val savedPercent: Int? get() = if (income <= 0.0) null else ((saved / income) * 100).toInt()
        val changeVsPreviousMonth: Int? get() =
            if (previousMonthSpent <= 0.0) null else (((spent - previousMonthSpent) / previousMonthSpent) * 100).toInt()
        val budgetUsedPercent: Int? get() = if (budget <= 0.0) null else ((spent / budget) * 100).toInt()
    }

    fun compute(transactions: List<KharchaTransaction>, month: YearMonth, zoneId: ZoneId, budget: Double): Summary {
        fun monthOf(tx: KharchaTransaction) = YearMonth.from(Instant.ofEpochMilli(tx.timestampMillis).atZone(zoneId))
        val inMonth = transactions.filter { monthOf(it) == month }
        val expenses = inMonth.filter { it.type == TxType.EXPENSE }
        val previous = month.minusMonths(1)
        return Summary(
            month = month,
            spent = expenses.sumOf { it.amount },
            payments = expenses.size,
            income = inMonth.filter { it.type == TxType.INCOME }.sumOf { it.amount },
            topCategories = expenses.groupBy { it.categoryId }
                .map { (id, list) -> id to list.sumOf { it.amount } }
                .sortedByDescending { it.second }
                .take(3),
            creditCard = expenses.filter { it.paymentMethod == KharchaPaymentMethod.CREDIT_CARD }.sumOf { it.amount },
            biggest = expenses.maxByOrNull { it.amount },
            previousMonthSpent = transactions
                .filter { it.type == TxType.EXPENSE && monthOf(it) == previous }
                .sumOf { it.amount },
            budget = budget
        )
    }
}
