package com.rupeeledger.app.kharcha.data

import com.rupeeledger.app.data.reminder.MonthlySummaryReceiver
import com.rupeeledger.app.data.reminder.MonthlySummaryScheduler
import com.rupeeledger.app.kharcha.model.KharchaPaymentMethod
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

class MonthlySummaryTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val dec = YearMonth.of(2026, 12)
    private var n = 0

    private fun tx(
        type: TxType, amount: Double, category: String, date: LocalDate,
        title: String = "x", method: KharchaPaymentMethod = KharchaPaymentMethod.UPI, time: LocalTime = LocalTime.NOON
    ) = KharchaTransaction(
        id = "t${n++}", type = type, title = title, categoryId = category, amount = amount, paymentMethod = method,
        timestampMillis = LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
    )

    private val list = listOf(
        tx(TxType.EXPENSE, 20_000.0, "bills", LocalDate.of(2026, 11, 5)),                    // November
        tx(TxType.INCOME, 50_000.0, "salary", LocalDate.of(2026, 12, 1)),
        tx(TxType.EXPENSE, 15_000.0, "bills", LocalDate.of(2026, 12, 3), title = "Rent"),
        tx(TxType.EXPENSE, 4_000.0, "food", LocalDate.of(2026, 12, 10)),
        tx(TxType.EXPENSE, 3_000.0, "shopping", LocalDate.of(2026, 12, 20), method = KharchaPaymentMethod.CREDIT_CARD),
        tx(TxType.EXPENSE, 2_000.0, "food", LocalDate.of(2026, 12, 31), time = LocalTime.of(23, 55)),
        tx(TxType.EXPENSE, 1_000.0, "transport", LocalDate.of(2026, 12, 15)),
        tx(TxType.EXPENSE, 9_999.0, "food", LocalDate.of(2027, 1, 1), time = LocalTime.of(0, 5)) // January
    )

    @Test
    fun monthTotalsAndSavings() {
        val s = MonthlySummary.compute(list, dec, zone, budget = 30_000.0)
        assertEquals(25_000.0, s.spent, 0.0)
        assertEquals(5, s.payments)
        assertEquals(50_000.0, s.income, 0.0)
        assertEquals(25_000.0, s.saved, 0.0)
        assertEquals(50, s.savedPercent)
        assertEquals(listOf("bills" to 15_000.0, "food" to 6_000.0, "shopping" to 3_000.0), s.topCategories)
        assertEquals(3_000.0, s.creditCard, 0.0)
        assertEquals("Rent", s.biggest?.title)
        assertEquals(20_000.0, s.previousMonthSpent, 0.0)
        assertEquals(25, s.changeVsPreviousMonth)
        assertEquals(83, s.budgetUsedPercent)
    }

    @Test
    fun noIncome_noSavingsLine() {
        val s = MonthlySummary.compute(list.filter { it.type == TxType.EXPENSE }, dec, zone, budget = 0.0)
        assertNull(s.savedPercent)
        assertNull(s.budgetUsedPercent)
        val (title, _, long) = MonthlySummaryReceiver.texts(s)
        assertEquals("December: ₹25,000 spent", title)
        assertTrue(long, !long.contains("Saved"))
    }

    @Test
    fun notificationText() {
        val (title, short, long) = MonthlySummaryReceiver.texts(MonthlySummary.compute(list, dec, zone, 30_000.0))
        assertEquals("December: ₹25,000 spent · saved ₹25,000", title)
        assertTrue(short, short.startsWith("Most on Bills ₹15,000 · 25% more than November"))
        assertTrue(long, long.contains("Saved ₹25,000 (50% of income)"))
        assertTrue(long, long.contains("Budget: 83% of ₹30,000 used"))
        assertTrue(long, long.contains("On credit card: ₹3,000"))
    }

    @Test
    fun overspentMonth() {
        val s = MonthlySummary.compute(
            listOf(tx(TxType.INCOME, 10_000.0, "salary", LocalDate.of(2026, 12, 1)), tx(TxType.EXPENSE, 12_000.0, "food", LocalDate.of(2026, 12, 2))),
            dec, zone, 0.0
        )
        val (title, _, long) = MonthlySummaryReceiver.texts(s)
        assertEquals("December: ₹12,000 spent · overspent ₹2,000", title)
        assertTrue(long, long.contains("Overspent by ₹2,000"))
    }

    @Test
    fun emptyMonth() {
        val (title, _, _) = MonthlySummaryReceiver.texts(MonthlySummary.compute(emptyList(), dec, zone, 0.0))
        assertEquals("Nothing recorded in December", title)
    }

    @Test
    fun firesOnThe1stAt10am() {
        assertEquals(LocalDateTime.of(2027, 1, 1, 10, 0), MonthlySummaryScheduler.nextFireTime(LocalDateTime.of(2026, 12, 29, 12, 0)))
        assertEquals(LocalDateTime.of(2027, 1, 1, 10, 0), MonthlySummaryScheduler.nextFireTime(LocalDateTime.of(2027, 1, 1, 9, 0)))
        assertEquals(LocalDateTime.of(2027, 2, 1, 10, 0), MonthlySummaryScheduler.nextFireTime(LocalDateTime.of(2027, 1, 1, 10, 30)))
    }
}
