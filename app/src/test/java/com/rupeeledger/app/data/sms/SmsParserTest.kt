package com.rupeeledger.app.data.sms

import com.rupeeledger.app.domain.model.PaymentMode
import com.rupeeledger.app.domain.model.TransactionCategory
import com.rupeeledger.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SmsParserTest {

    private val parser = SmsParser()
    private val sampleTime = 1_734_268_800_000L

    @Test
    fun `parses HDFC UPI debit SMS`() {
        val sms = "Sent Rs.450.50 From HDFC Bank A/C *1234 To SWIGGY On 15/12/24 Ref 435012345678 Not You? Call 18002586161"
        val txn = parser.parse("VM-HDFCBK", sms, sampleTime)

        assertNotNull(txn)
        assertEquals(450.50, txn!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, txn.type)
        assertEquals(PaymentMode.UPI, txn.paymentMode)
        assertEquals("HDFC", txn.bankName)
        assertEquals("1234", txn.accountLast4)
        assertEquals("435012345678", txn.referenceId)
        assertEquals(TransactionCategory.FOOD, txn.category)
    }

    @Test
    fun `parses HDFC Credit Card spend SMS`() {
        val sms = "Alert: You've spent Rs.1,299.00 on HDFC Bank Credit Card xx4821 at AMAZON INDIA on 2024-12-15. Avl lmt: Rs.85,000"
        val txn = parser.parse("AD-HDFCCC", sms, sampleTime)

        assertNotNull(txn)
        assertEquals(1299.00, txn!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, txn.type)
        assertEquals(PaymentMode.CREDIT_CARD, txn.paymentMode)
        assertEquals("HDFC", txn.bankName)
        assertEquals("4821", txn.accountLast4)
        assertEquals(TransactionCategory.SHOPPING, txn.category)
    }

    @Test
    fun `parses SBI UPI debit SMS`() {
        val sms = "Dear UPI user A/C X5678 debited by 350.0 on date 12Dec24 trf to ZOMATO Refno 434798765432. If not u? call 1800111109"
        val txn = parser.parse("JD-SBIUPI", sms, sampleTime)

        assertNotNull(txn)
        assertEquals(350.0, txn!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, txn.type)
        assertEquals(PaymentMode.UPI, txn.paymentMode)
        assertEquals("SBI", txn.bankName)
        assertEquals("5678", txn.accountLast4)
        assertEquals("434798765432", txn.referenceId)
        assertEquals(TransactionCategory.FOOD, txn.category)
    }

    @Test
    fun `parses ICICI salary credit SMS`() {
        val sms = "ICICI Bank Account XX9012 is credited with Rs 75,000.00 on 01-Dec-24 Info: SALARY NEFT. Avl Bal Rs 1,20,000.00"
        val txn = parser.parse("VK-ICICIB", sms, sampleTime)

        assertNotNull(txn)
        assertEquals(75000.0, txn!!.amount, 0.001)
        assertEquals(TransactionType.CREDIT, txn.type)
        assertEquals(PaymentMode.BANK_ACCOUNT, txn.paymentMode)
        assertEquals("ICICI", txn.bankName)
        assertEquals("9012", txn.accountLast4)
        assertEquals(TransactionCategory.SALARY, txn.category)
    }

    @Test
    fun `parses Axis Credit Card cashback SMS as credit`() {
        val sms = "Cashback of Rs.150.00 credited to your Axis Bank Credit Card XX4821 on 14-12-24."
        val txn = parser.parse("AX-AXISBK", sms, sampleTime)

        assertNotNull(txn)
        assertEquals(150.0, txn!!.amount, 0.001)
        assertEquals(TransactionType.CREDIT, txn.type)
        assertEquals(PaymentMode.CREDIT_CARD, txn.paymentMode)
        assertEquals(TransactionCategory.CASHBACK, txn.category)
    }

    @Test
    fun `parses Kotak UPI handle SMS`() {
        val sms = "Sent Rs.120.00 from Kotak Bank AC X3344 to chai@ybl on 12-12-24. UPI Ref 434711223344"
        val txn = parser.parse("VM-KOTAKB", sms, sampleTime)

        assertNotNull(txn)
        assertEquals(120.0, txn!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, txn.type)
        assertEquals(PaymentMode.UPI, txn.paymentMode)
        assertEquals("Kotak", txn.bankName)
        assertEquals("3344", txn.accountLast4)
        assertEquals("chai@ybl", txn.upiId)
    }

    @Test
    fun `ignores OTP messages`() {
        val sms = "123456 is your OTP for transaction of Rs.5,000.00 on HDFC Bank Card xx4821. Do not share OTP with anyone."
        assertNull(parser.parse("VM-HDFCBK", sms, sampleTime))
    }

    @Test
    fun `ignores failed transaction SMS`() {
        val sms = "Your UPI transaction of Rs.500.00 has failed due to insufficient balance."
        assertNull(parser.parse("JD-SBIUPI", sms, sampleTime))
    }

    @Test
    fun `ignores promotional loan offers`() {
        val sms = "Pre-approved instant personal loan offer of Rs.5,00,000 at 10.5% interest! Apply now."
        assertNull(parser.parse("AD-HDFCBK", sms, sampleTime))
    }
}
