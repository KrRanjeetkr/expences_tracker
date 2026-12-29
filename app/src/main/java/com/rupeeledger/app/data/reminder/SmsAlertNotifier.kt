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
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.TxType

/**
 * Posts an instant notification whenever a live incoming bank/UPI/card SMS
 * is automatically detected as a Debit (Expense) or Credit (Income).
 */
object SmsAlertNotifier {
    const val CHANNEL_ID = "kharcha_sms_alerts"

    fun showTransactionDetected(context: Context, tx: KharchaTransaction) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(manager)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            tx.id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isIncome = tx.type == TxType.INCOME
        val typeWord = if (isIncome) "Credit (Income)" else "Debit (Expense)"
        val signedAmt = KharchaFormatters.formatSigned(tx.amount, tx.type)
        val details = buildString {
            append(tx.title.ifBlank { tx.category.displayName })
            append(" · ")
            append(tx.category.displayName)
            append(" · ")
            append(tx.paymentMethod.label)
            if (tx.note.isNotBlank()) {
                append("\n")
                append(tx.note)
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$typeWord · $signedAmt")
            .setContentText("${tx.title} · ${tx.paymentMethod.label}")
            .setStyle(NotificationCompat.BigTextStyle().bigText(details))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        manager.notify(tx.id.hashCode(), notification)
    }

    private fun ensureChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SMS Transaction Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Instant alerts when Debit or Credit bank/UPI SMS arrive"
            }
            manager.createNotificationChannel(channel)
        }
    }
}
