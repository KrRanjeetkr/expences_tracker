package com.rupeeledger.app.kharcha.data

import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class SpendingAlertTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val dec = YearMonth.of(2026, 12)
    private var n = 0

    private fun tx(type: TxType, amount: Double, day: Int, month: YearMonth = dec) = KharchaTransaction(
        id = "t${n++}",
        type = type,
        title = "x",
        categoryId = "food",
        amount = amount,
        timestampMillis = LocalDateTime.of(month.year, month.monthValue, day, 12, 0).atZone(zone).toInstant().toEpochMilli()
    )

    @Test
    fun belowLimit_noAlert() {
        val list = listOf(tx(TxType.INCOME, 10_000.0, 1), tx(TxType.EXPENSE, 6_999.0, 5))
        assertNull(SpendingAlert.check(list, dec, zone, 70))
    }

    @Test
    fun exactlyAtLimit_noAlert_justAbove_alerts() {
        val at = listOf(tx(TxType.INCOME, 10_000.0, 1), tx(TxType.EXPENSE, 7_000.0, 5))
        assertNull(SpendingAlert.check(at, dec, zone, 70))
        val above = at + tx(TxType.EXPENSE, 1.0, 6)
        val status = SpendingAlert.check(above, dec, zone, 70)!!
        assertEquals(70, status.percentSpent)
        assertEquals(7_001.0, status.spent, 0.0)
    }

    @Test
    fun noIncomeThisMonth_neverAlerts() {
        val list = listOf(tx(TxType.EXPENSE, 50_000.0, 5))
        assertNull(SpendingAlert.check(list, dec, zone, 70))
    }

    @Test
    fun otherMonthsAreIgnored() {
        val nov = YearMonth.of(2026, 11)
        val list = listOf(
            tx(TxType.INCOME, 10_000.0, 1),
            tx(TxType.EXPENSE, 9_000.0, 20, nov),   // last month's spending doesn't count
            tx(TxType.EXPENSE, 1_000.0, 5)
        )
        assertNull(SpendingAlert.check(list, dec, zone, 70))
    }

    @Test
    fun overIncome_isFlagged() {
        val list = listOf(tx(TxType.INCOME, 10_000.0, 1), tx(TxType.EXPENSE, 12_500.0, 5))
        val status = SpendingAlert.check(list, dec, zone, 70)!!
        assertTrue(status.overIncome)
        assertEquals(125, status.percentSpent)
    }

    @Test
    fun customLimit_respected() {
        val list = listOf(tx(TxType.INCOME, 10_000.0, 1), tx(TxType.EXPENSE, 8_500.0, 5))
        assertNotNull(SpendingAlert.check(list, dec, zone, 80))
        assertNull(SpendingAlert.check(list, dec, zone, 90))
    }
}
