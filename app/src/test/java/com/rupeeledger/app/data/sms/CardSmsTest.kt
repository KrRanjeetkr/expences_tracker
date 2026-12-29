package com.rupeeledger.app.data.sms

import com.rupeeledger.app.domain.model.PaymentMode
import com.rupeeledger.app.domain.model.TransactionType
import org.junit.Assert.fail
import org.junit.Test

/**
 * Credit and debit card SMS.
 * - Spends on a credit card are expenses on "Credit card".
 * - Refunds, reversals and cashback to a credit card are money back (income).
 * - Paying the card bill is skipped on both sides (bank debit and card "payment received"):
 *   the purchases were already counted when the card was used, so counting the bill again
 *   would double the spending, and the card side is not real income.
 * - Debit card spends are expenses on "Debit card".
 */
class CardSmsTest {

    private val parser = SmsParser()
    private val time = 1_798_500_000_000L

    private data class Case(
        val sender: String,
        val body: String,
        val amount: Double,
        val type: TransactionType,
        val mode: PaymentMode
    )

    private val cc = PaymentMode.CREDIT_CARD
    private val dc = PaymentMode.DEBIT_CARD
    private val debit = TransactionType.DEBIT
    private val credit = TransactionType.CREDIT

    private val read = listOf(
        // Credit card spends
        Case("AD-HDFCBK", "Alert: You've spent Rs.1,299.00 on HDFC Bank Credit Card xx4821 at AMAZON INDIA on 2026-12-28. Avl lmt: Rs.85,000", 1299.0, debit, cc),
        Case("AD-ICICIB", "INR 2,499.00 spent using ICICI Bank Card XX9012 on 28-Dec-26 on AMAZON PAY IN. Avl Limit: INR 1,20,000.00. If not you, call 1800 2662", 2499.0, debit, cc),
        Case("JD-SBICRD", "Rs.1,050.00 spent on your SBI Credit Card ending 3344 at SWIGGY on 28/12/26. Trxn. not done by you? Report at https://sbicard.com/Dispute", 1050.0, debit, cc),
        Case("AX-AXISBK", "Spent INR 640.00 Axis Bank Card no. XX5566 28-12-26 18:40:02 IST UBER INDIA Avl Limit: INR 54,321.00", 640.0, debit, cc),
        Case("VM-KOTAKB", "Rs.899.00 spent on Kotak Credit Card x1122 on 28-Dec-2026 at MYNTRA. Avl limit Rs 45,000. Not you? Call 18602662666", 899.0, debit, cc),
        Case("VK-IDFCFB", "Your IDFC FIRST Bank Credit Card ending XX7788 has been used for INR 1,500.00 at DMART on 28/12/2026 14:10. Available limit INR 60,000.00", 1500.0, debit, cc),
        Case("AD-AMEXIN", "Alert: You've spent INR 3,200.00 on your AMEX card ** 41005 at TAJ HOTELS on 28 December 2026 at 08:10 PM IST.", 3200.0, debit, cc),
        Case("VM-HDFCBK", "Rs.150.00 debited from your HDFC Bank RuPay Credit Card XX4821 for UPI txn to BLINKIT on 28-12-26. UPI Ref 436511100099", 150.0, debit, cc),
        Case("VM-HDFCBK", "Txn Rs.799.00 On HDFC Bank Card 5678 At FLIPKART by UPI 436544455566 On 28-12 Not You? Call 18002586161/SMS BLOCK CC 5678 to 7308080808", 799.0, debit, cc),
        // Money back on a credit card
        Case("AD-HDFCBK", "Refund of Rs 599.00 from MYNTRA has been credited to your HDFC Bank Credit Card XX4821 on 28-12-26.", 599.0, credit, cc),
        Case("AD-ICICIB", "Dear Customer, INR 2,499.00 has been reversed to your ICICI Bank Credit Card XX9012 for AMAZON PAY IN on 28-Dec-26.", 2499.0, credit, cc),
        Case("JD-SBICRD", "Cashback of Rs 50.00 has been credited to your SBI Credit Card ending 3344 on 28/12/26.", 50.0, credit, cc),
        // Debit card spends
        Case("JD-SBIBNK", "Rs.500.00 spent on your SBI Debit Card ending 7788 at DMART on 28Dec26. Not you? call 1800111109", 500.0, debit, dc),
        Case("VM-HDFCBK", "Rs.300.00 debited from HDFC Bank Debit Card XX4321 at UBER INDIA on 2026-12-28:19:20:11. Avl bal: Rs.20,000.00", 300.0, debit, dc),
        Case("AX-ICICIT", "INR 1,100.00 spent on ICICI Bank Debit Card XX6655 on 28-Dec-26 at RELIANCE SMART. Avl Bal INR 9,000.00", 1100.0, debit, dc)
    )

    private val billPayments = listOf(
        "AD-HDFCBK" to "Payment of Rs 12,450.00 has been received on your HDFC Bank Credit Card XX4821 on 28-12-26. Thank you.",
        "AD-ICICIB" to "Dear Customer, we have received payment of INR 12,450.00 towards your ICICI Bank Credit Card XX9012 on 28-Dec-26. Thank you.",
        "JD-SBICRD" to "Thank you for your payment of Rs.12,450.00 towards your SBI Credit Card ending 3344 received on 28/12/26.",
        "VM-AXISBK" to "Payment of INR 8,000.00 received on Axis Bank Credit Card XX5566 on 28-12-26. Your available limit is INR 62,321.00",
        "AD-ICICIT" to "ICICI Bank Acct XX123 debited for Rs 12,450.00 on 28-Dec-26 towards Credit Card payment XX9012. Avl Bal INR 30,000.00",
        "VM-HDFCBK" to "Rs.12,450.00 debited from A/c XX4321 on 28-12-26 for BillDesk HDFC CC payment. Avl bal:INR 20,000.00",
        "AD-HDFCBK" to "Sent Rs.12,450.00 From HDFC Bank A/C *4321 To CRED Club On 28/12/26 Ref 436511122299 Not You? Call 18002586161"
    )

    @Test
    fun cardSms_areReadWithTheRightCard() {
        val problems = read.mapNotNull { c ->
            val tx = parser.parse(c.sender, c.body, time)
            when {
                tx == null -> "NOT READ  ${c.body.take(70)}"
                kotlin.math.abs(tx.amount - c.amount) > 0.001 -> "AMOUNT ${tx.amount}  ${c.body.take(60)}"
                tx.type != c.type -> "TYPE ${tx.type}  ${c.body.take(60)}"
                tx.paymentMode != c.mode -> "MODE ${tx.paymentMode}  ${c.body.take(60)}"
                else -> null
            }
        }
        if (problems.isNotEmpty()) fail("${problems.size} of ${read.size} wrong:\n" + problems.joinToString("\n"))
    }

    @Test
    fun creditCardBillPayments_areNotCountedTwice() {
        val wrong = billPayments.mapNotNull { (s, b) ->
            parser.parse(s, b, time)?.let { "${it.type} ${it.amount}  ${b.take(70)}" }
        }
        if (wrong.isNotEmpty()) fail("Bill payments should be skipped:\n" + wrong.joinToString("\n"))
    }
}
