package com.rupeeledger.app.kharcha.data

import com.rupeeledger.app.data.reminder.WeeklySummaryReceiver
import com.rupeeledger.app.data.reminder.WeeklySummaryScheduler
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
import java.time.ZoneId

class WeeklySummaryTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val sunday = LocalDate.of(2027, 1, 3)        // week is Mon 28 Dec – Sun 3 Jan
    private val monday = LocalDate.of(2026, 12, 28)
    private var n = 0

    private fun tx(
        type: TxType,
        amount: Double,
        category: String,
        date: LocalDate,
        title: String = "x",
        method: KharchaPaymentMethod = KharchaPaymentMethod.UPI,
        time: LocalTime = LocalTime.NOON
    ) = KharchaTransaction(
        id = "t${n++}", type = type, title = title, categoryId = category, amount = amount,
        paymentMethod = method,
        timestampMillis = LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
    )

    private val list = listOf(
        // last week (21–27 Dec): ₹2,000
        tx(TxType.EXPENSE, 2_000.0, "food", LocalDate.of(2026, 12, 27), time = LocalTime.of(23, 50)),
        // this week, spread over the month boundary
        tx(TxType.EXPENSE, 500.0, "food", monday, time = LocalTime.of(0, 10)),
        tx(TxType.EXPENSE, 1_000.0, "shopping", LocalDate.of(2026, 12, 29), title = "Amazon", method = KharchaPaymentMethod.CREDIT_CARD),
        tx(TxType.EXPENSE, 300.0, "food", LocalDate.of(2027, 1, 2)),
        tx(TxType.EXPENSE, 700.0, "food", sunday, time = LocalTime.of(21, 0)),
        tx(TxType.INCOME, 40_000.0, "salary", LocalDate.of(2027, 1, 1)),
        // next Monday: not this week
        tx(TxType.EXPENSE, 9_999.0, "bills", sunday.plusDays(1))
    )

    @Test
    fun weekIsMondayToSunday_acrossMonths() {
        val s = WeeklySummary.compute(list, sunday, zone)
        assertEquals(monday, s.weekStart)
        assertEquals(sunday, s.weekEnd)
        assertEquals(2_500.0, s.spent, 0.0)
        assertEquals(4, s.payments)
        assertEquals(40_000.0, s.received, 0.0)
        assertEquals("food", s.topCategoryId)
        assertEquals(1_500.0, s.topCategoryAmount, 0.0)
        assertEquals(1_000.0, s.creditCard, 0.0)
        assertEquals("Amazon", s.biggest?.title)
        assertEquals(2_000.0, s.lastWeekSpent, 0.0)
        assertEquals(25, s.changeVsLastWeek)
    }

    @Test
    fun noSpendingLastWeek_noComparison() {
        val s = WeeklySummary.compute(list.drop(1), sunday, zone)
        assertNull(s.changeVsLastWeek)
    }

    @Test
    fun notificationText() {
        val (title, short, long) = WeeklySummaryReceiver.texts(WeeklySummary.compute(list, sunday, zone))
        assertEquals("This week: ₹2,500 spent · 25% more than last week", title)
        assertTrue(short, short.startsWith("Most on Food ₹1,500"))
        assertTrue(long, long.contains("28 Dec – 3 Jan: ₹2,500 in 4 payments"))
        assertTrue(long, long.contains("Biggest: ₹1,000 · Amazon (Tue)"))
        assertTrue(long, long.contains("On credit card: ₹1,000"))
    }

    @Test
    fun quietWeek() {
        val (title, _, _) = WeeklySummaryReceiver.texts(WeeklySummary.compute(emptyList(), sunday, zone))
        assertEquals("No spending recorded this week", title)
    }

    @Test
    fun firesNextSundayAt930pm() {
        val tue = LocalDateTime.of(2026, 12, 29, 12, 0)
        assertEquals(LocalDateTime.of(2027, 1, 3, 21, 30), WeeklySummaryScheduler.nextFireTime(tue))
        val sunEarly = LocalDateTime.of(2027, 1, 3, 20, 0)
        assertEquals(LocalDateTime.of(2027, 1, 3, 21, 30), WeeklySummaryScheduler.nextFireTime(sunEarly))
        val sunLate = LocalDateTime.of(2027, 1, 3, 22, 0)
        assertEquals(LocalDateTime.of(2027, 1, 10, 21, 30), WeeklySummaryScheduler.nextFireTime(sunLate))
    }
}
