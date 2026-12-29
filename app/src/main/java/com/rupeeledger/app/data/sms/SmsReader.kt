package com.rupeeledger.app.data.sms

import android.content.Context
import android.provider.Telephony
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class RawSmsMessage(
    val sender: String,
    val body: String,
    val timestampMillis: Long
)

@Singleton
class SmsReader @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /**
     * Reads SMS inbox messages via ContentResolver.
     * Requires android.permission.READ_SMS to be granted.
     */
    fun readInboxMessages(sinceTimestampMillis: Long? = null): List<RawSmsMessage> {
        val messages = mutableListOf<RawSmsMessage>()
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        val selection = if (sinceTimestampMillis != null && sinceTimestampMillis > 0L) {
            "${Telephony.Sms.DATE} >= ?"
        } else {
            null
        }
        val selectionArgs = if (sinceTimestampMillis != null && sinceTimestampMillis > 0L) {
            arrayOf(sinceTimestampMillis.toString())
        } else {
            null
        }
        val sortOrder = "${Telephony.Sms.DATE} DESC"

        val cursor = try {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )
        } catch (_: SecurityException) {
            null
        }

        cursor?.use {
            val addressIndex = it.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)
            val dateIndex = it.getColumnIndex(Telephony.Sms.DATE)

            while (it.moveToNext()) {
                val address = if (addressIndex >= 0) it.getString(addressIndex).orEmpty() else ""
                val body = if (bodyIndex >= 0) it.getString(bodyIndex).orEmpty() else ""
                val date = if (dateIndex >= 0) it.getLong(dateIndex) else 0L
                if (body.isNotBlank() && date > 0L) {
                    messages.add(
                        RawSmsMessage(
                            sender = address,
                            body = body,
                            timestampMillis = date
                        )
                    )
                }
            }
        }
        return messages
    }
}
