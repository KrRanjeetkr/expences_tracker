package com.rupeeledger.app.kharcha.data

import com.rupeeledger.app.data.reminder.DailyReminderReceiver
import com.rupeeledger.app.kharcha.model.KharchaPaymentMethod
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class DailySummaryTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 12, 29)
    private var n = 0

    private fun tx(
        type: TxType,
        amount: Double,
        category: String,
        date: LocalDate = today,
        hour: Int = 12,
        method: KharchaPaymentMethod = KharchaPaymentMethod.UPI
    ) = KharchaTransaction(
        id = "t${n++}",
        type = type,
        title = "x",
        categoryId = category,
        amount = amount,
        paymentMethod = method,
        timestampMillis = LocalDateTime.of(date, java.time.LocalTime.of(hour, 0)).atZone(zone).toInstant().toEpochMilli()
    )

    @Test
    fun countsOnlyToday_andFindsTopCategory() {
        val list = listOf(
            tx(TxType.INCOME, 50_000.0, "salary", today.withDayOfMonth(1)),
            tx(TxType.EXPENSE, 10_000.0, "bills", today.withDayOfMonth(5)),
            tx(TxType.EXPENSE, 300.0, "food", hour = 9),
            tx(TxType.EXPENSE, 400.0, "food", hour = 13, method = KharchaPaymentMethod.CREDIT_CARD),
            tx(TxType.EXPENSE, 250.0, "transport", hour = 23),
            tx(TxType.EXPENSE, 999.0, "shopping", today.minusDays(1), hour = 23) // yesterday 11 PM
        )
        val s = DailySummary.compute(list, today, zone)
        assertEquals(950.0, s.spentToday, 0.0)
        assertEquals(3, s.paymentsToday)
        assertEquals("food", s.topCategoryId)
        assertEquals(700.0, s.topCategoryAmount, 0.0)
        assertEquals(400.0, s.creditCardToday, 0.0)
        assertEquals(11_949.0, s.monthSpent, 0.0)
        assertEquals(23, s.monthPercentOfIncome)
    }

    @Test
    fun noIncome_meansNoPercent() {
        val s = DailySummary.compute(listOf(tx(TxType.EXPENSE, 100.0, "food")), today, zone)
        assertNull(s.monthPercentOfIncome)
    }

    @Test
    fun notificationText_withSpending() {
        val list = listOf(
            tx(TxType.INCOME, 10_000.0, "salary", today.withDayOfMonth(1)),
            tx(TxType.EXPENSE, 600.0, "food"),
            tx(TxType.EXPENSE, 400.0, "shopping", method = KharchaPaymentMethod.CREDIT_CARD)
        )
        val (title, short, long) = DailyReminderReceiver.texts(DailySummary.compute(list, today, zone))
        assertTrue(title, title.startsWith("Today: ₹1,000 spent in 2 payments"))
        assertTrue(short, short.contains("Credit card ₹400"))
        assertTrue(long, long.contains("December so far: ₹1,000 spent · 10% of income"))
    }

    @Test
    fun notificationText_quietDay() {
        val (title, _, long) = DailyReminderReceiver.texts(DailySummary.compute(emptyList(), today, zone))
        assertEquals("No spending recorded today", title)
        assertTrue(long, long.contains("Paid in cash?"))
    }
}
