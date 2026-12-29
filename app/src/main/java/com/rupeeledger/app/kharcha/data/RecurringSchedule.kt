package com.rupeeledger.app.kharcha.data

import com.rupeeledger.app.kharcha.model.RecurringItem
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

/**
 * Due-date rules for recurring payments, kept free of Android/Room so they can be unit-tested.
 *
 * - An item is due once a month, on [RecurringItem.dayOfMonth]; in shorter months (day 31 in
 *   February, say) it falls on the month's last day.
 * - The first occurrence is the first due day on or after the day the item was created, so adding
 *   "Rent, day 5" on the 28th starts next month instead of back-dating this one.
 * - Missed months are caught up: if the app wasn't opened for a while, every due day since
 *   creation up to today is returned.
 *
 * The creation day is encoded in the id ("rec_<epochDay>_<random>") so no schema change is needed.
 */
object RecurringSchedule {

    private val ID_PATTERN = Regex("^rec_(\\d+)_")

    fun newId(today: LocalDate): String =
        "rec_${today.toEpochDay()}_${UUID.randomUUID().toString().take(8)}"

    /** Day the item was created; items without an encoded day count from [fallback]. */
    fun startDate(item: RecurringItem, fallback: LocalDate): LocalDate =
        ID_PATTERN.find(item.id)?.groupValues?.get(1)?.toLongOrNull()
            ?.let { LocalDate.ofEpochDay(it) } ?: fallback

    fun dueDateIn(month: YearMonth, dayOfMonth: Int): LocalDate =
        month.atDay(dayOfMonth.coerceIn(1, month.lengthOfMonth()))

    /** Every due date from creation up to and including [today], oldest first. */
    fun dueDates(item: RecurringItem, today: LocalDate): List<LocalDate> {
        val start = startDate(item, today)
        if (start.isAfter(today)) return emptyList()
        val dates = mutableListOf<LocalDate>()
        var month = YearMonth.from(start)
        val last = YearMonth.from(today)
        while (!month.isAfter(last)) {
            val due = dueDateIn(month, item.dayOfMonth)
            if (!due.isBefore(start) && !due.isAfter(today)) dates += due
            month = month.plusMonths(1)
        }
        return dates
    }

    /**
     * The next due date on or after [today]; with [includeToday] = false, strictly after it (used
     * once today's occurrence has already been added, so the list says "next 28 Jan", not "today").
     */
    fun nextDueDate(item: RecurringItem, today: LocalDate, includeToday: Boolean = true): LocalDate {
        val start = startDate(item, today)
        val earliest = if (includeToday) today else today.plusDays(1)
        val from = if (start.isAfter(earliest)) start else earliest
        val thisMonth = dueDateIn(YearMonth.from(from), item.dayOfMonth)
        return if (thisMonth.isBefore(from)) dueDateIn(YearMonth.from(from).plusMonths(1), item.dayOfMonth) else thisMonth
    }

    /** Stable key for one occurrence; used both as the transaction id and as the "done" marker. */
    fun occurrenceKey(itemId: String, due: LocalDate): String = "${itemId}_${YearMonth.from(due)}"
}
