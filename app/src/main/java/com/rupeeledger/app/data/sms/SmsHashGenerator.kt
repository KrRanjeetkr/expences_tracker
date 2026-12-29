package com.rupeeledger.app.data.sms

import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

object SmsHashGenerator {
    /**
     * Generates a deterministic SHA-256 hash using:
     * (timestamp rounded down to the minute) + normalized amount + trimmed raw SMS body.
     */
    fun generate(timestampMillis: Long, amount: Double, rawSmsBody: String): String {
        val timestampMinute = timestampMillis / 60_000L
        val normalizedAmount = String.format(Locale.US, "%.2f", amount)
        val normalizedBody = rawSmsBody.trim().replace(Regex("\\s+"), " ")
        val payload = "$timestampMinute|$normalizedAmount|$normalizedBody"
        return sha256(payload)
    }

    fun generateManual(amount: Double, timestampMillis: Long, merchant: String): String {
        val payload = "manual|${UUID.randomUUID()}|$timestampMillis|$amount|$merchant"
        return sha256(payload)
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return buildString(bytes.size * 2) {
            for (byte in bytes) {
                val value = byte.toInt() and 0xFF
                append(HEX_CHARS[value ushr 4])
                append(HEX_CHARS[value and 0x0F])
            }
        }
    }

    private const val HEX_CHARS = "0123456789abcdef"
}
