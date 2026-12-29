package com.rupeeledger.app.data.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SmsHashGeneratorTest {

    @Test
    fun `hash is deterministic within the same minute`() {
        val base = 1_734_268_800_000L // exact minute boundary
        val body = "Rs.500.00 debited from A/c XX1234"
        val hash1 = SmsHashGenerator.generate(base, 500.0, body)
        val hash2 = SmsHashGenerator.generate(base + 45_000L, 500.00, "  $body  ")

        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
    }

    @Test
    fun `hash changes across different minutes or amounts`() {
        val base = 1_734_268_800_000L
        val body = "Rs.500.00 debited from A/c XX1234"
        val hashA = SmsHashGenerator.generate(base, 500.0, body)
        val hashNextMinute = SmsHashGenerator.generate(base + 60_000L, 500.0, body)
        val hashDiffAmount = SmsHashGenerator.generate(base, 501.0, body)

        assertNotEquals(hashA, hashNextMinute)
        assertNotEquals(hashA, hashDiffAmount)
    }
}
