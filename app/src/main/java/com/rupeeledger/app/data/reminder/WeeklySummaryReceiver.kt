package com.rupeeledger.app.data.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.rupeeledger.app.MainActivity
import com.rupeeledger.app.R
import com.rupeeledger.app.kharcha.data.DailySummary
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.data.KharchaRepository
import com.rupeeledger.app.kharcha.data.WeeklySummary
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.inject.Inject

/**
 * Sunday 9:30 PM: the week's spending (Monday to Sunday), compared with last week.
 * Half an hour after the daily summary so the two don't arrive together.
 */
@AndroidEntryPoint
class WeeklySummaryReceiver : BroadcastReceiver() {

    @Inject lateinit var repository: KharchaRepository

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        WeeklySummaryScheduler.schedule(appContext) // one-shot alarm: book next Sunday first
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                runCatching { repository.weekSummary() }.getOrNull()?.let { show(appContext, it) }
            } finally {
                pending.finish()
            }
        }
    }

    private fun show(context: Context, summary: WeeklySummary.Summary) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Weekly summary", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Sunday night: what you spent this week and how it compares with last week"
                }
            )
        }
        val open = PendingIntent.getActivity(
            context,
            1002,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val (title, short, long) = texts(summary)
        manager.notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(short)
                .setStyle(NotificationCompat.BigTextStyle().bigText(long))
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
        )
    }

    companion object {
        const val CHANNEL_ID = "kharcha_weekly_summary"
        const val NOTIFICATION_ID = 2200
        private val dayFmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
        private val weekdayFmt = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

        /** Title, one-line text, and the expanded text. Public for tests. */
        fun texts(s: WeeklySummary.Summary): Triple<String, String, String> {
            val inr = { v: Double -> KharchaFormatters.formatINR(v) }
            val range = "${s.weekStart.format(dayFmt)} – ${s.weekEnd.format(dayFmt)}"
            if (s.payments == 0) {
                val lines = buildList {
                    add("$range: no spending recorded.")
                    if (s.received > 0) add("Received: ${inr(s.received)}")
                    add("Paid in cash? Add it so your totals stay right.")
                }
                return Triple("No spending recorded this week", "Paid in cash? Add it so your totals stay right.", lines.joinToString("\n"))
            }
            val change = s.changeVsLastWeek?.let { pct ->
                when {
                    pct > 0 -> "$pct% more than last week"
                    pct < 0 -> "${-pct}% less than last week"
                    else -> "same as last week"
                }
            }
            val title = buildString {
                append("This week: ${inr(s.spent)} spent")
                change?.let { append(" · $it") }
            }
            val topLine = "Most on ${DailySummary.categoryLabel(s.topCategoryId)} ${inr(s.topCategoryAmount)}"
            val short = "$topLine · ${inr(s.dailyAverage)} a day"
            val payments = if (s.payments == 1) "1 payment" else "${s.payments} payments"
            val lines = buildList {
                add("$range: ${inr(s.spent)} in $payments")
                if (s.lastWeekSpent > 0) add("Last week: ${inr(s.lastWeekSpent)}${change?.let { " ($it)" } ?: ""}")
                add(topLine)
                s.biggest?.let { b ->
                    val day = b.timestampMillis.let {
                        java.time.Instant.ofEpochMilli(it).atZone(ZoneId.of("Asia/Kolkata")).toLocalDate().format(weekdayFmt)
                    }
                    add("Biggest: ${inr(b.amount)} · ${b.title.ifBlank { b.category.displayName }} ($day)")
                }
                if (s.creditCard > 0) add("On credit card: ${inr(s.creditCard)}")
                if (s.received > 0) add("Received: ${inr(s.received)}")
                add("Daily average: ${inr(s.dailyAverage)}")
            }
            return Triple(title, short, lines.joinToString("\n"))
        }
    }
}

/** Books the next Sunday 9:30 PM as a one-shot alarm inside a 15-minute window. */
object WeeklySummaryScheduler {
    private const val REQUEST_CODE = 2200
    private const val WINDOW_MILLIS = 15 * 60 * 1000L
    private val zone: ZoneId = ZoneId.of("Asia/Kolkata")

    fun nextFireTime(now: LocalDateTime): LocalDateTime {
        val thisSunday = now.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)).atTime(21, 30)
        return if (thisSunday.isAfter(now)) thisSunday else thisSunday.plusWeeks(1)
    }

    private fun pendingIntent(context: Context) = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, WeeklySummaryReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun schedule(context: Context) {
        val at = nextFireTime(LocalDateTime.now(zone)).atZone(zone).toInstant().toEpochMilli()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW_MILLIS, pendingIntent(context))
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent(context))
    }
}
