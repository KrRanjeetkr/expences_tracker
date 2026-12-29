package com.rupeeledger.app.kharcha.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Injectable clock so screens and unit tests can pin "today" (e.g., 2026-12-22).
 */
interface ClockProvider {
    val zoneId: ZoneId
    fun nowMillis(): Long
    fun today(): LocalDate = Instant.ofEpochMilli(nowMillis()).atZone(zoneId).toLocalDate()
    fun currentTime(): LocalTime = Instant.ofEpochMilli(nowMillis()).atZone(zoneId).toLocalTime()
    fun currentMonth(): YearMonth = YearMonth.from(today())
}

@Singleton
class SystemClockProvider @Inject constructor() : ClockProvider {
    override val zoneId: ZoneId = ZoneId.of("Asia/Kolkata")
    override fun nowMillis(): Long = System.currentTimeMillis()
}

class FixedClockProvider(
    private val fixedMillis: Long,
    override val zoneId: ZoneId = ZoneId.of("Asia/Kolkata")
) : ClockProvider {
    override fun nowMillis(): Long = fixedMillis
}
