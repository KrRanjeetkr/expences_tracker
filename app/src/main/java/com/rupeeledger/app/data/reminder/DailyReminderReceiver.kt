package com.rupeeledger.app.data.reminder

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.rupeeledger.app.kharcha.data.DailySummary
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.data.KharchaRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.rupeeledger.app.MainActivity
import com.rupeeledger.app.R
import java.util.Calendar

/**
 * Fires once a day (9 PM by default) and shows today's spending summary, read from the local
 * database: what was spent and received today, the biggest category, credit card use, and how
 * the month is going against income. With nothing recorded it nudges to add cash spends.
 */
@AndroidEntryPoint
class DailyReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var repository: KharchaRepository

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        // The alarm is one-shot (see ReminderScheduler); book tomorrow's before doing anything else.
        ReminderScheduler.scheduleDaily(
            appContext,
            hour = intent.getIntExtra(ReminderScheduler.EXTRA_HOUR, 21),
            minute = intent.getIntExtra(ReminderScheduler.EXTRA_MINUTE, 0)
        )
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val summary = runCatching { repository.todaySummary() }.getOrNull()
                show(appContext, summary)
            } finally {
                pending.finish()
            }
        }
    }

    private fun show(context: Context, summary: DailySummary.Summary?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(manager)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (title, short, long) = texts(summary)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(short)
            .setStyle(NotificationCompat.BigTextStyle().bigText(long))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun ensureChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily summary",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Each evening: what you spent today and how the month is going"
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "kharcha_daily_reminder"
        const val NOTIFICATION_ID = 2100

        /** Title, one-line text, and the expanded text. Public for tests. */
        fun texts(s: DailySummary.Summary?): Triple<String, String, String> {
            if (s == null) {
                return Triple("Log today's expenses", "Take 10 seconds to keep your Kharcha budget on track.",
                    "Take 10 seconds to keep your Kharcha budget on track.")
            }
            val inr = { v: Double -> KharchaFormatters.formatINR(v) }
            val monthLine = buildString {
                append("${KharchaFormatters.formatFullMonth(s.month)} so far: ${inr(s.monthSpent)} spent")
                s.monthPercentOfIncome?.let { append(" · $it% of income") }
            }
            if (s.paymentsToday == 0) {
                val lines = buildList {
                    if (s.receivedToday > 0) add("Received today: ${inr(s.receivedToday)}")
                    add(monthLine)
                    add("Paid in cash? Tap to add it.")
                }
                return Triple("No spending recorded today", "Paid in cash? Tap to add it.", lines.joinToString("\n"))
            }
            val payments = if (s.paymentsToday == 1) "1 payment" else "${s.paymentsToday} payments"
            val title = "Today: ${inr(s.spentToday)} spent in $payments"
            val topLine = "Most on ${DailySummary.categoryLabel(s.topCategoryId)} ${inr(s.topCategoryAmount)}"
            val short = buildString {
                append(topLine)
                if (s.creditCardToday > 0) append(" · Credit card ${inr(s.creditCardToday)}")
            }
            val lines = buildList {
                add(topLine)
                if (s.creditCardToday > 0) add("On credit card: ${inr(s.creditCardToday)}")
                if (s.receivedToday > 0) add("Received today: ${inr(s.receivedToday)}")
                add(monthLine)
            }
            return Triple(title, short, lines.joinToString("\n"))
        }
    }
}

/**
 * Books the evening summary as a one-shot alarm inside a 15-minute window, then the receiver
 * books the next day. A repeating inexact alarm was allowed to drift by up to 18 hours, so the
 * "9 PM" summary could arrive the next afternoon. An exact alarm would need a special permission.
 */
object ReminderScheduler {
    private const val REQUEST_CODE = 2100
    private const val WINDOW_MILLIS = 15 * 60 * 1000L
    const val EXTRA_HOUR = "hour"
    const val EXTRA_MINUTE = "minute"

    fun scheduleDaily(context: Context, hour: Int = 21, minute: Int = 0) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DailyReminderReceiver::class.java)
            .putExtra(EXTRA_HOUR, hour)
            .putExtra(EXTRA_MINUTE, minute)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, cal.timeInMillis, WINDOW_MILLIS, pendingIntent)
    }

    fun cancelDaily(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DailyReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
