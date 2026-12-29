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
import com.rupeeledger.app.kharcha.data.MonthlySummary
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject

/**
 * The 1st of each month, 10 AM: the month that just ended. How much came in and went out, what
 * was saved, the biggest categories, credit card use, and the change from the month before.
 * Sent the morning after the month closes so late-night payments on the last day are included.
 */
@AndroidEntryPoint
class MonthlySummaryReceiver : BroadcastReceiver() {

    @Inject lateinit var repository: KharchaRepository

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        MonthlySummaryScheduler.schedule(appContext) // one-shot alarm: book next month first
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                runCatching { repository.lastMonthSummary() }.getOrNull()?.let { show(appContext, it) }
            } finally {
                pending.finish()
            }
        }
    }

    private fun show(context: Context, summary: MonthlySummary.Summary) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Monthly summary", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "On the 1st: last month's income, spending and savings"
                }
            )
        }
        val open = PendingIntent.getActivity(
            context,
            1003,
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
        const val CHANNEL_ID = "kharcha_monthly_summary"
        const val NOTIFICATION_ID = 2300

        /** Title, one-line text, and the expanded text. Public for tests. */
        fun texts(s: MonthlySummary.Summary): Triple<String, String, String> {
            val inr = { v: Double -> KharchaFormatters.formatINR(v) }
            val name = KharchaFormatters.formatFullMonth(s.month)
            if (s.payments == 0 && s.income <= 0.0) {
                return Triple(
                    "Nothing recorded in $name",
                    "Add your income and spending to see your monthly summary.",
                    "Nothing recorded in $name.\nAdd your income and spending to see your monthly summary."
                )
            }
            val change = s.changeVsPreviousMonth?.let { pct ->
                when {
                    pct > 0 -> "$pct% more than ${KharchaFormatters.formatFullMonth(s.month.minusMonths(1))}"
                    pct < 0 -> "${-pct}% less than ${KharchaFormatters.formatFullMonth(s.month.minusMonths(1))}"
                    else -> "same as ${KharchaFormatters.formatFullMonth(s.month.minusMonths(1))}"
                }
            }
            val savedLine = when {
                s.income <= 0.0 -> null
                s.saved >= 0 -> "Saved ${inr(s.saved)} (${s.savedPercent}% of income)"
                else -> "Overspent by ${inr(-s.saved)}"
            }
            val title = "$name: ${inr(s.spent)} spent" + (savedLine?.let { if (s.saved >= 0) " · saved ${inr(s.saved)}" else " · overspent ${inr(-s.saved)}" } ?: "")
            val short = buildString {
                s.topCategories.firstOrNull()?.let { (id, amt) -> append("Most on ${DailySummary.categoryLabel(id)} ${inr(amt)}") }
                change?.let { if (isNotEmpty()) append(" · "); append(it) }
                if (isEmpty()) append("${s.payments} payments")
            }
            val payments = if (s.payments == 1) "1 payment" else "${s.payments} payments"
            val lines = buildList {
                if (s.income > 0) add("Income: ${inr(s.income)}")
                add("Spent: ${inr(s.spent)} in $payments")
                savedLine?.let { add(it) }
                if (s.previousMonthSpent > 0) add("Previous month: ${inr(s.previousMonthSpent)}${change?.let { " ($it)" } ?: ""}")
                s.budgetUsedPercent?.let { add("Budget: ${it}% of ${inr(s.budget)} used") }
                if (s.topCategories.isNotEmpty()) {
                    add("Top: " + s.topCategories.joinToString(", ") { (id, amt) -> "${DailySummary.categoryLabel(id)} ${inr(amt)}" })
                }
                s.biggest?.let { add("Biggest: ${inr(it.amount)} · ${it.title.ifBlank { it.category.displayName }}") }
                if (s.creditCard > 0) add("On credit card: ${inr(s.creditCard)}")
            }
            return Triple(title, short, lines.joinToString("\n"))
        }
    }
}

/** Books the next 1st-of-month 10 AM as a one-shot alarm inside a 15-minute window. */
object MonthlySummaryScheduler {
    private const val REQUEST_CODE = 2300
    private const val WINDOW_MILLIS = 15 * 60 * 1000L
    private val zone: ZoneId = ZoneId.of("Asia/Kolkata")

    fun nextFireTime(now: LocalDateTime): LocalDateTime {
        val thisMonth = now.toLocalDate().withDayOfMonth(1).atTime(10, 0)
        return if (thisMonth.isAfter(now)) thisMonth else thisMonth.plusMonths(1)
    }

    private fun pendingIntent(context: Context) = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, MonthlySummaryReceiver::class.java),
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
