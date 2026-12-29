package com.rupeeledger.app.kharcha.data

import com.rupeeledger.app.kharcha.model.RecurringItem
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RecurringScheduleTest {

    private fun item(created: LocalDate, day: Int) = RecurringItem(
        id = "rec_${created.toEpochDay()}_abcd1234",
        title = "Rent",
        categoryId = "bills",
        amount = 15000.0,
        dayOfMonth = day
    )

    @Test
    fun `created after this month's day starts next month`() {
        val rent = item(LocalDate.of(2026, 12, 28), day = 5)
        assertEquals(emptyList<LocalDate>(), RecurringSchedule.dueDates(rent, LocalDate.of(2026, 12, 31)))
        assertEquals(listOf(LocalDate.of(2027, 1, 5)), RecurringSchedule.dueDates(rent, LocalDate.of(2027, 1, 5)))
        assertEquals(LocalDate.of(2027, 1, 5), RecurringSchedule.nextDueDate(rent, LocalDate.of(2026, 12, 28)))
    }

    @Test
    fun `due on the day it is created`() {
        val today = LocalDate.of(2026, 12, 28)
        assertEquals(listOf(today), RecurringSchedule.dueDates(item(today, day = 28), today))
    }

    @Test
    fun `missed months are caught up`() {
        val sip = item(LocalDate.of(2026, 10, 1), day = 10)
        assertEquals(
            listOf(LocalDate.of(2026, 10, 10), LocalDate.of(2026, 11, 10), LocalDate.of(2026, 12, 10)),
            RecurringSchedule.dueDates(sip, LocalDate.of(2026, 12, 28))
        )
    }

    @Test
    fun `day 31 falls on the last day of short months`() {
        val salary = item(LocalDate.of(2027, 1, 31), day = 31)
        assertEquals(
            listOf(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 28)),
            RecurringSchedule.dueDates(salary, LocalDate.of(2027, 3, 1))
        )
    }

    @Test
    fun `occurrence key is stable per month`() {
        assertEquals("rec_1_x_2027-02", RecurringSchedule.occurrenceKey("rec_1_x", LocalDate.of(2027, 2, 28)))
    }

    @Test
    fun `next due skips today once it has been added`() {
        val today = LocalDate.of(2026, 12, 28)
        val rent = item(today, day = 28)
        assertEquals(today, RecurringSchedule.nextDueDate(rent, today))
        assertEquals(LocalDate.of(2027, 1, 28), RecurringSchedule.nextDueDate(rent, today, includeToday = false))
    }
}
