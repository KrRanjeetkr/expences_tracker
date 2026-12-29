package com.rupeeledger.app.kharcha

import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.data.KharchaStats
import com.rupeeledger.app.kharcha.model.KharchaBudget
import com.rupeeledger.app.kharcha.model.KharchaPaymentMethod
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.MonthSummary
import com.rupeeledger.app.kharcha.model.StatsPeriod
import com.rupeeledger.app.kharcha.model.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.YearMonth

class KharchaStatsTest {

    private val today = LocalDate.of(2026, 12, 22)
    private val month = YearMonth.of(2026, 12)

    private fun ms(iso: String): Long = OffsetDateTime.parse(iso).toInstant().toEpochMilli()

    private val sampleTxns = listOf(
        KharchaTransaction("1", TxType.INCOME, "Salary", "salary", 85_000.0, "INR", KharchaPaymentMethod.NETBANKING, ms("2026-12-01T10:00:00+05:30")),
        KharchaTransaction("2", TxType.EXPENSE, "Food total", "food", 12_300.0, "INR", KharchaPaymentMethod.UPI, ms("2026-12-10T12:00:00+05:30")),
        KharchaTransaction("3", TxType.EXPENSE, "Bills total", "bills", 9_800.0, "INR", KharchaPaymentMethod.UPI, ms("2026-12-11T12:00:00+05:30")),
        KharchaTransaction("4", TxType.EXPENSE, "Shopping total", "shopping", 7_650.0, "INR", KharchaPaymentMethod.CARD, ms("2026-12-14T12:00:00+05:30")),
        KharchaTransaction("5", TxType.EXPENSE, "Transport total", "transport", 5_200.0, "INR", KharchaPaymentMethod.UPI, ms("2026-12-18T12:00:00+05:30")),
        KharchaTransaction("6", TxType.EXPENSE, "Entertainment total", "entertainment", 3_500.0, "INR", KharchaPaymentMethod.CARD, ms("2026-12-20T12:00:00+05:30"))
    )

    private val history = listOf(
        MonthSummary("2026-11", income = 85_000.0, expenses = 47_600.0, spentByDay22 = 42_660.0)
    )

    @Test
    fun `reproduces all BUILD_SPEC section 7 numbers`() {
        val snap = KharchaStats.computeMonthSnapshot(
            allTransactions = sampleTxns,
            monthHistory = history,
            month = month,
            today = today,
            monthlyBudget = 60_000.0
        )

        assertEquals(38_450.0, snap.spent, 0.01)
        assertEquals(85_000.0, snap.income, 0.01)
        assertEquals(46_550.0, snap.saved, 0.01)
        assertEquals(55, snap.savingsRate)
        assertEquals(64, snap.budgetUsedPct)
        assertEquals(21_550.0, snap.left, 0.01)
        assertEquals(9, snap.daysLeft)
        assertEquals(2_394.0, snap.safePerDay, 0.01)
        assertEquals(4_131, snap.paceDiff)
        assertEquals(4_210.0, snap.vsLastMonth!!, 0.5)
        assertEquals(100, snap.categoryShares.sumOf { it.pct })
        assertEquals(listOf(32, 20, 25, 14, 9), snap.categoryShares.map { it.pct })
    }

    @Test
    fun `sorts over-budget category first`() {
        val budgets = listOf(
            KharchaBudget("b_food", "food", "2026-12", 20_000.0),
            KharchaBudget("b_ent", "entertainment", "2026-12", 3_000.0)
        )
        val cards = KharchaStats.computeBudgetCards(budgets, sampleTxns, month)
        assertEquals("entertainment", cards.first().budget.categoryId)
        assertTrue(cards.first().isOver)
        assertEquals(500.0, cards.first().overBy, 0.01)
    }

    @Test
    fun `indian number formatting and keypad rules`() {
        assertEquals("₹1,24,500", KharchaFormatters.formatINR(124_500.0))
        assertEquals("\u2212₹486", KharchaFormatters.formatSigned(486.0, TxType.EXPENSE))
        assertEquals("+₹85,000", KharchaFormatters.formatSigned(85_000.0, TxType.INCOME))
        assertEquals("₹38.4k", KharchaFormatters.formatCompact(38_450.0))
        assertEquals("₹1.2L", KharchaFormatters.formatCompact(120_000.0))

        assertEquals("0.", KharchaFormatters.applyKeypadKey("", "."))
        assertEquals("12.34", KharchaFormatters.applyKeypadKey("12.34", "5"))
        assertEquals("7", KharchaFormatters.applyKeypadKey("0", "7"))
        assertEquals("12", KharchaFormatters.applyKeypadKey("123", "DEL"))
    }

    @Test
    fun `week period scopes to the trailing 7 days`() {
        // today = 22 Dec, window = 16..22 Dec: only Transport (18th) and Entertainment (20th) fall inside.
        val snap = KharchaStats.computeStatsSnapshot(
            period = StatsPeriod.WEEK,
            allTransactions = sampleTxns,
            monthHistory = history,
            month = month,
            today = today,
            monthlyBudget = 60_000.0
        )

        assertEquals(StatsPeriod.WEEK, snap.period)
        assertEquals(8_700.0, snap.spent, 0.01) // 5,200 + 3,500
        assertEquals(0.0, snap.income, 0.01)
        assertEquals(7, snap.dailyTotals.size)
        assertEquals(7, snap.bucketLabels.size)
        assertEquals(60_000.0 * 7.0 / 31.0, snap.budget, 0.01)
    }

    @Test
    fun `year period aggregates all twelve months`() {
        val snap = KharchaStats.computeStatsSnapshot(
            period = StatsPeriod.YEAR,
            allTransactions = sampleTxns,
            monthHistory = history,
            month = month,
            today = today,
            monthlyBudget = 60_000.0
        )

        assertEquals(StatsPeriod.YEAR, snap.period)
        assertEquals(38_450.0, snap.spent, 0.01) // every Dec expense, all within 2026
        assertEquals(85_000.0, snap.income, 0.01)
        assertEquals(12, snap.dailyTotals.size)
        assertEquals(38_450.0, snap.dailyTotals[11], 0.01) // December bucket
        assertEquals(720_000.0, snap.budget, 0.01) // 60,000 * 12
    }

    @Test
    fun `month period still reproduces the base snapshot numbers`() {
        val snap = KharchaStats.computeStatsSnapshot(
            period = StatsPeriod.MONTH,
            allTransactions = sampleTxns,
            monthHistory = history,
            month = month,
            today = today,
            monthlyBudget = 60_000.0
        )

        assertEquals(StatsPeriod.MONTH, snap.period)
        assertEquals(38_450.0, snap.spent, 0.01)
        assertEquals(64, snap.budgetUsedPct)
        assertEquals(listOf(32, 20, 25, 14, 9), snap.categoryShares.map { it.pct })
    }
}
