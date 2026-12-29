package com.rupeeledger.app.data.sms

import com.rupeeledger.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

/**
 * Common Indian bank SMS formats for online payments (UPI, cards, IMPS/NEFT, auto-debit).
 * Each must become an entry with the right amount and direction; OTPs and promos must not.
 */
class OnlinePaymentSmsTest {

    private val parser = SmsParser()
    private val time = 1_798_500_000_000L

    private data class Case(val sender: String, val body: String, val amount: Double, val type: TransactionType)

    private val debit = TransactionType.DEBIT
    private val credit = TransactionType.CREDIT

    private val cases = listOf(
        Case("AX-ICICIT", "ICICI Bank Acct XX123 debited for Rs 250.00 on 28-Dec-26; BLINKIT credited. UPI:436512345678. Call 18002662 for dispute. SMS BLOCK 123 to 9215676766.", 250.0, debit),
        Case("VM-AXISBK", "INR 1,200.00 debited\nA/c no. XX4567\n28-12-26, 14:22:10\nUPI/P2M/436598765432/PHONEPE MERCHANT\nNot you? SMS BLOCKUPI Cust ID to 919951860002\nAxis Bank", 1200.0, debit),
        Case("JM-KOTAKB", "Sent Rs.99.00 from Kotak Bank AC X9876 to paytmqr@paytm on 28-12-26.UPI Ref 436511122233. Not you, https://kotak.com/KBANKT/Fraud", 99.0, debit),
        Case("VK-SBIUPI", "Dear UPI user A/C X1111 debited by 75.0 on date 28Dec26 trf to RAPIDO Refno 436533344455 If not u? call-1800111109 for other services-18001234-SBI", 75.0, debit),
        Case("AD-HDFCBK", "Sent Rs.560.00\nFrom HDFC Bank A/C *4321\nTo ZEPTO\nOn 28/12/26\nRef 436577788899\nNot You?\nCall 18002586161/SMS BLOCK UPI to 7308080808", 560.0, debit),
        Case("BP-PNBSMS", "Your A/c XX7788 is debited for Rs.300.00 on 28-12-2026 by UPI Ref No 436500011122. Avl Bal Rs 12,345.67 -PNB", 300.0, debit),
        Case("VM-BOBTXN", "Rs.450.00 transferred from A/c ...2233 to:UPI/436522233344. Total Bal:Rs.9876.00CR. Avlbl Amt:Rs.9876.00(28-12-2026 13:05:11) - Bank of Baroda", 450.0, debit),
        Case("AD-ICICIB", "INR 2,499.00 spent using ICICI Bank Card XX9012 on 28-Dec-26 on AMAZON PAY IN. Avl Limit: INR 1,20,000.00. If not you, call 1800 2662/SMS BLOCK 9012 to 9215676766", 2499.0, debit),
        Case("VM-HDFCBK", "Txn Rs.799.00 On HDFC Bank Card 5678 At FLIPKART by UPI 436544455566 On 28-12 Not You? Call 18002586161/SMS BLOCK CC 5678 to 7308080808", 799.0, debit),
        Case("JD-SBICRD", "Rs.1,050.00 spent on your SBI Credit Card ending 3344 at SWIGGY on 28/12/26. Trxn. not done by you? Report at https://sbicard.com/Dispute", 1050.0, debit),
        Case("AX-AXISBK", "Spent INR 640.00 Axis Bank Card no. XX5566 28-12-26 18:40:02 IST UBER INDIA Avl Limit: INR 54,321.00 Not you? SMS BLOCK 5566 to 919951860002", 640.0, debit),
        Case("VM-HDFCBK", "Rs.5,000.00 debited from A/c XX4321 on 28-12-26 to A/c XX9988 (IMPS Ref No. 436512312312). Avl bal:INR 20,000.00. Not you? Call 18002586161", 5000.0, debit),
        Case("AD-ICICIT", "Your account XX123 is debited with INR 15,000.00 on 28-Dec-26 towards NEFT-N123456789-RENT PAYMENT. Avl Bal INR 40,000.00", 15000.0, debit),
        Case("VM-KOTAKB", "Rs 649.00 debited from Kotak Bank a/c XX9876 towards NETFLIX on 28-12-2026 via e-mandate. UMRN KKBK0000000000012345", 649.0, debit),
        Case("JM-PAYTMB", "Paid Rs.120 to Chai Point from Paytm Payments Bank a/c XX4455 on 28-12-2026. UPI Ref: 436500099988.", 120.0, debit),
        Case("VK-IDFCFB", "Your A/C XXXXX6789 has been debited with INR 330.00 on 28/12/2026 13:20 towards UPI/BigBasket/436577700011. Avl Bal: INR 8,000.00. IDFC FIRST Bank", 330.0, debit),
        // Money coming in
        Case("AD-HDFCBK", "Update! INR 45,000.00 deposited in HDFC Bank A/c XX4321 on 28-DEC-26 for NEFT Cr-ACME TECH PVT LTD-SALARY DEC.Avl bal INR 65,000.00", 45000.0, credit),
        Case("VM-SBIUPI", "Dear SBI UPI User, ur A/cX1111 credited by Rs500 on 28Dec26 by (Ref no 436511100022)", 500.0, credit),
        Case("AX-ICICIT", "Dear Customer, Acct XX123 is credited with Rs 250.00 on 28-Dec-26 from RAHUL K. UPI:436533300044-ICICI Bank.", 250.0, credit)
    )

    @Test
    fun onlinePaymentSms_areReadCorrectly() {
        val problems = cases.mapNotNull { c ->
            val tx = parser.parse(c.sender, c.body, time)
            when {
                tx == null -> "NOT READ   [${c.sender}] ${c.body.take(60)}"
                kotlin.math.abs(tx.amount - c.amount) > 0.001 -> "AMOUNT ${tx.amount} != ${c.amount}  [${c.sender}] ${c.body.take(60)}"
                tx.type != c.type -> "TYPE ${tx.type} != ${c.type}  [${c.sender}] ${c.body.take(60)}"
                else -> null
            }
        }
        if (problems.isNotEmpty()) fail("${problems.size} of ${cases.size} wrong:\n" + problems.joinToString("\n"))
    }

    @Test
    fun otpsPromosAndRequests_areIgnored() {
        val noise = listOf(
            "AD-HDFCBK" to "OTP for txn of Rs.2,499.00 at AMAZON on HDFC Bank card ending 5678 is 482913. Valid till 13:05. Do not share OTP for security reasons.",
            "VM-ICICIB" to "Get a Personal Loan of up to Rs 5,00,000 instantly! Pre-approved offer for you. Click https://icici.co/xyz T&C",
            "JD-SBIUPI" to "RAHUL K has requested money from you Rs 300.00 on your UPI app. On approving the request, the money will be debited from your account.",
            "VM-AXISBK" to "Your Axis Bank credit card bill of Rs 12,450.00 is due on 05-01-27. Minimum amount due Rs 620.00. Pay now to avoid charges.",
            "AX-AIRTEL" to "Recharge with Rs 299 and get 1.5GB/day for 28 days. Recharge now: i.airtel.in/recharge"
        )
        val wrong = noise.filter { (s, b) -> parser.parse(s, b, time) != null }
        assertEquals("These should be ignored:\n" + wrong.joinToString("\n") { it.second.take(70) }, 0, wrong.size)
    }

    @Test
    fun emptyBody_isIgnored() {
        assertNull(parser.parse("VM-HDFCBK", "", time))
    }
}
