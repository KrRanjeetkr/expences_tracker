package com.rupeeledger.app.kharcha.data

import com.rupeeledger.app.kharcha.model.KharchaPaymentMethod
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.TxType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** The numbers behind the Sunday-night "your week" notification. A week runs Monday to Sunday. */
object WeeklySummary {

    data class Summary(
        val weekStart: LocalDate,
        val weekEnd: LocalDate,
        val spent: Double,
        val payments: Int,
        val received: Double,
        val topCategoryId: String?,
        val topCategoryAmount: Double,
        val creditCard: Double,
        val biggest: KharchaTransaction?,
        val lastWeekSpent: Double
    ) {
        val dailyAverage: Double get() = spent / 7.0
        /** Percent change against last week; null when last week had no spending to compare. */
        val changeVsLastWeek: Int? get() =
            if (lastWeekSpent <= 0.0) null else (((spent - lastWeekSpent) / lastWeekSpent) * 100).toInt()
    }

    /** Monday of the week that contains [day]. */
    fun weekStartOf(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun compute(transactions: List<KharchaTransaction>, anyDayInWeek: LocalDate, zoneId: ZoneId): Summary {
        val start = weekStartOf(anyDayInWeek)
        val end = start.plusDays(6)
        val lastStart = start.minusWeeks(1)
        fun dateOf(tx: KharchaTransaction) = Instant.ofEpochMilli(tx.timestampMillis).atZone(zoneId).toLocalDate()
        fun inRange(tx: KharchaTransaction, from: LocalDate, to: LocalDate) = dateOf(tx).let { !it.isBefore(from) && !it.isAfter(to) }

        val week = transactions.filter { inRange(it, start, end) }
        val expenses = week.filter { it.type == TxType.EXPENSE }
        val top = expenses.groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .maxByOrNull { it.value }
        return Summary(
            weekStart = start,
            weekEnd = end,
            spent = expenses.sumOf { it.amount },
            payments = expenses.size,
            received = week.filter { it.type == TxType.INCOME }.sumOf { it.amount },
            topCategoryId = top?.key,
            topCategoryAmount = top?.value ?: 0.0,
            creditCard = expenses.filter { it.paymentMethod == KharchaPaymentMethod.CREDIT_CARD }.sumOf { it.amount },
            biggest = expenses.maxByOrNull { it.amount },
            lastWeekSpent = transactions
                .filter { it.type == TxType.EXPENSE && inRange(it, lastStart, start.minusDays(1)) }
                .sumOf { it.amount }
        )
    }
}
