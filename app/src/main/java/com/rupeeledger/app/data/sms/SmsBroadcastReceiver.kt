package com.rupeeledger.app.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.rupeeledger.app.data.reminder.SmsAlertNotifier
import com.rupeeledger.app.di.IoDispatcher
import com.rupeeledger.app.kharcha.data.KharchaRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Manifest-registered BroadcastReceiver for live SMS_RECEIVED broadcasts.
 * - Concatenates multipart SMS messages
 * - Classifies Debit (Expense) vs Credit (Income / Refund / Cashback) via SmsParser
 * - Deduplicates via SHA-256 hash and saves into Kharcha Room DB (live UI update via Flow)
 * - Emits an in-app live event AND posts an instant system notification
 */
@AndroidEntryPoint
class SmsBroadcastReceiver : BroadcastReceiver() {

    @Inject
    lateinit var smsParser: SmsParser

    @Inject
    lateinit var kharchaRepository: KharchaRepository

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val appContext = context.applicationContext
        // Concatenate multipart SMS messages from the same sender
        val grouped = messages.groupBy { it.originatingAddress.orEmpty() }
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + ioDispatcher).launch {
            try {
                val parsed = grouped.mapNotNull { (sender, parts) ->
                    val fullBody = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
                    val timestamp = parts.maxOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()
                    smsParser.parse(
                        senderAddress = sender,
                        body = fullBody,
                        timestampMillis = timestamp
                    )
                }
                if (parsed.isNotEmpty()) {
                    val newlyInserted = kharchaRepository.saveParsedSmsTransactions(
                        parsed = parsed,
                        emitLiveEvent = true
                    )
                    Log.d(TAG, "Auto-synced ${newlyInserted.size} new transaction(s) from broadcast")
                    newlyInserted.forEach { tx ->
                        SmsAlertNotifier.showTransactionDetected(appContext, tx)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process incoming SMS broadcast", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "KharchaSmsReceiver"
    }
}
