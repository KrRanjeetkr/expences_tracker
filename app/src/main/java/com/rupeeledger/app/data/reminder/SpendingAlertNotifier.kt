package com.rupeeledger.app.data.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.rupeeledger.app.MainActivity
import com.rupeeledger.app.R
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.data.SpendingAlert
import com.rupeeledger.app.kharcha.model.KharchaTransaction

/**
 * The "you've spent most of your income" reminder, shown after a payment pushes the month past
 * the user's limit. One notification per month, replaced by each new payment so they don't pile up.
 */
object SpendingAlertNotifier {
    const val CHANNEL_ID = "kharcha_spending_alerts"

    fun show(context: Context, status: SpendingAlert.Status, payment: KharchaTransaction) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Spending alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "When this month's spending goes past your limit of monthly income"
                }
            )
        }

        val open = PendingIntent.getActivity(
            context,
            CHANNEL_ID.hashCode(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val monthName = KharchaFormatters.formatFullMonth(status.month)
        val spent = KharchaFormatters.formatINR(status.spent)
        val income = KharchaFormatters.formatINR(status.income)
        val title = if (status.overIncome) {
            "You've spent more than you earned in $monthName"
        } else {
            "${status.percentSpent}% of this month's income spent"
        }
        val paidTo = payment.title.ifBlank { payment.category.displayName }
        val body = "$spent spent of $income earned in $monthName. " +
            "Latest: ${KharchaFormatters.formatINR(payment.amount)} · $paidTo."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()

        manager.notify(notificationId(status), notification)
    }

    private fun notificationId(status: SpendingAlert.Status) = 70_000 + status.month.year * 12 + status.month.monthValue
}
