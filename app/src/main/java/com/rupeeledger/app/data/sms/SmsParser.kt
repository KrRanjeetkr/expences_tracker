package com.rupeeledger.app.data.sms

import com.rupeeledger.app.domain.model.PaymentMode
import com.rupeeledger.app.domain.model.Transaction
import com.rupeeledger.app.domain.model.TransactionType
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmsParser @Inject constructor() {

    fun parse(
        senderAddress: String,
        body: String,
        timestampMillis: Long
    ): Transaction? {
        val cleanedBody = body.trim().replace(Regex("\\s+"), " ")
        if (cleanedBody.length < 15) return null

        val lower = cleanedBody.lowercase()
        if (shouldIgnore(lower)) return null

        val type = detectTransactionType(lower) ?: return null
        val amount = extractAmount(cleanedBody) ?: return null
        if (amount <= 0.0 || amount > MAX_REASONABLE_AMOUNT) return null

        val paymentMode = detectPaymentMode(cleanedBody, lower)
        val bankName = detectBankName(senderAddress, cleanedBody)
        val accountLast4 = extractLast4(cleanedBody)
        val upiId = extractUpiId(cleanedBody)
        val referenceId = extractReferenceId(cleanedBody)
        val merchant = extractMerchant(cleanedBody, upiId, type, bankName)
        val category = CategoryClassifier.classify(
            merchant = merchant,
            rawBody = cleanedBody,
            type = type,
            mode = paymentMode
        )

        val smsHash = SmsHashGenerator.generate(
            timestampMillis = timestampMillis,
            amount = amount,
            rawSmsBody = cleanedBody
        )

        return Transaction(
            smsHash = smsHash,
            amount = amount,
            type = type,
            paymentMode = paymentMode,
            category = category,
            merchant = merchant,
            bankName = bankName,
            accountLast4 = accountLast4,
            upiId = upiId,
            referenceId = referenceId,
            timestampMillis = timestampMillis,
            rawSmsBody = cleanedBody,
            senderAddress = senderAddress.trim().ifBlank { null },
            isManual = false
        )
    }

    private fun shouldIgnore(lower: String): Boolean {
        if (IGNORED_STRONG_PATTERNS.any { it.containsMatchIn(lower) }) return true

        // Ignore OTPs unless it's clearly a completed transaction statement
        val hasOtpWord = OTP_REGEX.containsMatchIn(lower)
        val hasCompletedWord = COMPLETED_TXN_REGEX.containsMatchIn(lower)
        if (hasOtpWord && !hasCompletedWord) return true

        // Ignore bill-due / payment reminders that are not actual debits/credits
        if (REMINDER_REGEX.containsMatchIn(lower) && !hasCompletedWord) return true

        // Ignore promotional / offer SMS that lack account/card context
        val hasPromo = PROMO_REGEX.containsMatchIn(lower)
        if (hasPromo && !hasCompletedWord) return true

        // Paying a credit card bill is neither new spending nor income: the purchases were already
        // counted when the card was used. Skip both the bank's debit and the card's "payment received".
        if (CARD_BILL_PAYMENT_PATTERNS.any { it.containsMatchIn(lower) }) return true

        // Ignore pure "request" / collect requests on UPI
        if (lower.contains("has requested money") || lower.contains("collect request")) return true

        return false
    }

    private fun detectTransactionType(lower: String): TransactionType? {
        // Check explicit credit phrases first when refunds/cashbacks mention "spent"/"card"
        val hasRefundOrCashbackCredit = CREDIT_OVERRIDE_PATTERNS.any { it.containsMatchIn(lower) }
        if (hasRefundOrCashbackCredit) return TransactionType.CREDIT

        val creditMatches = CREDIT_PATTERNS.count { it.containsMatchIn(lower) }
        val debitMatches = DEBIT_PATTERNS.count { it.containsMatchIn(lower) }

        if (creditMatches == 0 && debitMatches == 0) return null

        // Resolve ambiguous messages (e.g., "debited from A/c ... merchant credited")
        if (debitMatches > 0 && creditMatches > 0) {
            // "X debited ... to Y credited" -> user's account was debited
            val firstDebit = DEBIT_PATTERNS.mapNotNull { it.find(lower)?.range?.first }.minOrNull() ?: Int.MAX_VALUE
            val firstCredit = CREDIT_PATTERNS.mapNotNull { it.find(lower)?.range?.first }.minOrNull() ?: Int.MAX_VALUE
            return if (firstDebit <= firstCredit) TransactionType.DEBIT else TransactionType.CREDIT
        }

        return if (creditMatches > 0) TransactionType.CREDIT else TransactionType.DEBIT
    }

    private fun detectPaymentMode(body: String, lower: String): PaymentMode {
        // "Debit Card" is named outright; check it first so "HDFC Bank Debit Card" isn't a credit card.
        if (DEBIT_CARD_REGEX.containsMatchIn(lower)) return PaymentMode.DEBIT_CARD
        val isCreditCard = CREDIT_CARD_REGEX.containsMatchIn(lower) || CARD_LIMIT_REGEX.containsMatchIn(lower)
        if (isCreditCard) return PaymentMode.CREDIT_CARD

        val isUpi = UPI_REGEX.containsMatchIn(lower) || UPI_HANDLE_REGEX.containsMatchIn(body)
        if (isUpi) return PaymentMode.UPI

        // Some banks (e.g. HDFC: "Sent Rs.450 From HDFC Bank A/C *1234 To SWIGGY On .. Ref 435012345678")
        // never say "UPI". The tell is a "sent ... to" payment carrying a 12-digit RRN, which is the UPI
        // reference format. IMPS also uses 12-digit RRNs, so skip anything naming NEFT/IMPS/RTGS.
        val looksLikeUpiTransfer = SENT_TO_REGEX.containsMatchIn(lower) &&
            UPI_RRN_REGEX.containsMatchIn(lower) &&
            !BANK_TRANSFER_REGEX.containsMatchIn(lower)
        if (looksLikeUpiTransfer) return PaymentMode.UPI

        // Debit card spends are mapped to the underlying Bank Account
        return PaymentMode.BANK_ACCOUNT
    }

    private fun extractAmount(body: String): Double? {
        for (pattern in AMOUNT_PATTERNS) {
            val match = pattern.find(body) ?: continue
            val rawNumber = match.groupValues[1].replace(",", "").trim()
            val parsed = rawNumber.toDoubleOrNull()
            if (parsed != null && parsed > 0.0) {
                return parsed
            }
        }
        return null
    }

    private fun detectBankName(sender: String, body: String): String? {
        val combined = "$sender $body".uppercase()
        for ((name, keywords) in BANK_KEYWORDS) {
            if (keywords.any { combined.contains(it) }) {
                return name
            }
        }
        // Fallback: parse DLT sender header like VM-HDFCBK, AD-ICICIB, JD-SBIUPI
        val headerMatch = SENDER_CODE_REGEX.find(sender.uppercase())
        if (headerMatch != null) {
            val code = headerMatch.groupValues[1]
            if (code.length in 3..8) return code
        }
        return null
    }

    private fun extractLast4(body: String): String? {
        for (pattern in LAST4_PATTERNS) {
            val match = pattern.find(body) ?: continue
            val digits = match.groupValues[1].filter(Char::isDigit)
            if (digits.length >= 3) {
                return if (digits.length > 4) digits.takeLast(4) else digits
            }
        }
        return null
    }

    private fun extractUpiId(body: String): String? {
        val match = UPI_HANDLE_REGEX.find(body) ?: return null
        val candidate = match.groupValues[1].trim().trimEnd('.', ',', ';')
        return candidate.takeIf { it.contains('@') && !it.endsWith(".com", ignoreCase = true) }
    }

    private fun extractReferenceId(body: String): String? {
        for (pattern in REF_ID_PATTERNS) {
            val match = pattern.find(body) ?: continue
            val ref = match.groupValues[1].trim()
            if (ref.length >= 6) return ref
        }
        return null
    }

    private fun extractMerchant(
        body: String,
        upiId: String?,
        type: TransactionType,
        bankName: String?
    ): String {
        for (pattern in MERCHANT_PATTERNS) {
            val match = pattern.find(body) ?: continue
            val raw = cleanMerchantName(match.groupValues[1])
            if (isValidMerchant(raw)) {
                return raw
            }
        }
        if (!upiId.isNullOrBlank()) {
            val handlePrefix = upiId.substringBefore('@')
                .replace(Regex("[._-]+"), " ")
                .trim()
            val cleaned = cleanMerchantName(handlePrefix)
            if (isValidMerchant(cleaned)) return cleaned
        }
        return when {
            type == TransactionType.CREDIT && body.contains("cashback", ignoreCase = true) -> "Cashback"
            type == TransactionType.CREDIT && body.contains("refund", ignoreCase = true) -> "Refund"
            type == TransactionType.CREDIT && body.contains("salary", ignoreCase = true) -> "Salary Credit"
            type == TransactionType.CREDIT && body.contains("interest", ignoreCase = true) -> "Interest Credit"
            type == TransactionType.CREDIT -> bankName?.let { "$it Credit" } ?: "Bank Credit"
            else -> bankName?.let { "$it Debit" } ?: "Unknown Merchant"
        }
    }

    private fun cleanMerchantName(raw: String): String {
        var cleaned = raw
            // Strip trailing bank boilerplate ("...on 15/12", "Avl Bal ...", "Ref 1234", "Not You?..."),
            // but only when the stop-word is a standalone token. The letter look-behind/look-ahead keep
            // merchant names like "SALON", "AMAZON", "ONGC" or "REFINERY" from being truncated at an
            // embedded "on"/"ref"/etc.
            .replace(
                Regex(
                    "(?<![A-Za-z])(?:on|via|using|ref(?:no|\\.?|erence)?|utr|upi|avl|avail|bal|balance|not you|if not|call|sms|to block|for more|info)(?![A-Za-z]).*$",
                    RegexOption.IGNORE_CASE
                ),
                ""
            )
            .replace(Regex("[;|*]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimEnd('.', ',', '-', ':', '/')
        // Strip leading "UPI/P2M/123456/" prefixes
        cleaned = cleaned.replace(Regex("^(?:UPI|IMPS|NEFT|RTGS|POS|PUR)/?(?:P2M|P2P)?/?\\d*/?", RegexOption.IGNORE_CASE), "")
            .trim()
        if (cleaned.length > 36) {
            cleaned = cleaned.take(36).trim()
        }
        return if (cleaned.all { it.isUpperCase() || !it.isLetter() } && cleaned.length > 4) {
            cleaned.lowercase().split(" ").joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
        } else {
            cleaned
        }
    }

    private fun isValidMerchant(candidate: String): Boolean {
        if (candidate.length < 2) return false
        val lower = candidate.lowercase()
        if (lower.all { it.isDigit() }) return false
        val blacklist = setOf(
            "your", "the", "bank", "account", "a/c", "ac", "acct", "card", "credit card",
            "debit card", "upi", "inr", "rs", "credited", "debited", "date", "null", "na"
        )
        return lower !in blacklist
    }

    private companion object {
        const val MAX_REASONABLE_AMOUNT = 10_00_00_000.0 // 10 Crore INR sanity cap

        val IGNORED_STRONG_PATTERNS = listOf(
            Regex("\\b(?:transaction|txn|payment)\\s+(?:has\\s+)?(?:failed|declined|unsuccessful|cancelled|canceled)\\b"),
            Regex("\\bcould not be processed\\b"),
            Regex("\\binsufficient (?:funds|balance)\\b"),
            Regex("\\bdo not share\\b.*\\botp\\b"),
            Regex("\\bcredit limit\\s+(?:increased|enhanced|updated|changed|revised)\\b"),
            Regex("\\be-?statement\\s+(?:is\\s+)?(?:generated|ready|available)\\b"),
            Regex("\\bminimum amount due\\b"),
            Regex("\\blogin\\s+(?:alert|otp|attempt)\\b"),
            Regex("\\bavailable balance\\s+is\\b(?!.*(?:debited|credited|spent|paid|sent|received))"),
            Regex("\\bbalance enquiry\\b"),
            Regex("\\bkyc\\b.*\\b(?:update|pending|expired)\\b"),
            Regex("\\bmandate\\s+(?:created|registered|cancelled|modified)\\b")
        )

        val OTP_REGEX = Regex("\\b(?:otp|one time password|verification code|secret code|mpin|cvv)\\b")
        val COMPLETED_TXN_REGEX = Regex("\\b(?:debited|credited|spent|paid|sent|received|withdrawn|deposited|refunded|reversed|purchase)\\b")
        val REMINDER_REGEX = Regex("\\b(?:is due on|due date|will be auto-?debited|reminder|please pay|pay now|upcoming)\\b")
        val PROMO_REGEX = Regex("\\b(?:pre-?approved|loan offer|get up to|flat \\d+%|cashback offer|apply now|exclusive offer|win rs|free credit)\\b")

        val CREDIT_OVERRIDE_PATTERNS = listOf(
            Regex("\\brefund(?:ed)?\\b.*\\b(?:credited|processed|initiated|received)\\b"),
            Regex("\\bcashback\\s+(?:of\\s+)?(?:rs|inr|₹).*\\bcredited\\b"),
            Regex("\\bamount\\s+reversed\\b"),
            Regex("\\bcredited\\s+back\\b")
        )

        val CREDIT_PATTERNS = listOf(
            Regex("\\bcredited\\b"),
            Regex("\\bdeposited\\b"),
            Regex("\\breceived\\b"),
            Regex("\\brefund(?:ed)?\\b"),
            Regex("\\bcashback\\b"),
            Regex("\\breversed\\b"),
            Regex("\\bsalary\\s+cr\\b"),
            Regex("\\bpayment\\s+received\\b")
        )

        val DEBIT_PATTERNS = listOf(
            Regex("\\bdebited\\b"),
            Regex("\\bspent\\b"),
            Regex("\\bpaid\\b"),
            Regex("\\bsent\\b"),
            Regex("\\bwithdrawn\\b"),
            Regex("\\bpurchase\\s+(?:of|at|on)\\b"),
            Regex("\\bcharged\\b"),
            Regex("\\btrf\\s+to\\b"),
            Regex("\\btransferred\\s+to\\b"),
            // IDFC FIRST: "Credit Card ending XX7788 has been used for INR 1,500.00"
            Regex("\\bused\\s+for\\s+(?:rs\\.?|inr|₹)"),
            // Bank of Baroda: "Rs.450.00 transferred from A/c ...2233 to:UPI/..."
            Regex("\\btransferred\\s+from\\s+(?:your\\s+)?a/?c\\b"),
            // HDFC cards: "Txn Rs.799.00 On HDFC Bank Card 5678 At FLIPKART"
            Regex("\\btxn\\s+(?:of\\s+)?(?:rs\\.?|inr|₹)\\s*[\\d,]+(?:\\.\\d+)?\\s+(?:on|at)\\b"),
            Regex("\\btransaction\\s+of\\b.*\\bdone\\s+on\\b")
        )

        val CREDIT_CARD_REGEX = Regex("\\b(?:credit\\s*card|cc\\s+(?:xx|\\*|ending)|card\\s+no\\.?\\s*(?:xx|\\*)|(?:hdfc|sbi|icici|axis|kotak|idfc\\s+first|yes|indusind|rbl|au|hsbc|sc|citi)\\s+(?:bank\\s+)?card|onecard|amex(?:\\s+card)?)\\b")
        val DEBIT_CARD_REGEX = Regex("\\b(?:debit\\s*card|dc\\s+(?:xx|\\*|ending)|atm\\s+card)\\b")
        // Only credit cards quote a spending limit; debit cards quote a balance.
        val CARD_LIMIT_REGEX = Regex("\\b(?:avl\\.?|available)\\s+(?:lmt|limit)\\b")
        val CARD_BILL_PAYMENT_PATTERNS = listOf(
            // Card side: "Payment of Rs X has been received on your ... Credit Card", "Thank you for your payment ... towards your SBI Credit Card"
            Regex("\\bpayment\\b.{0,60}\\breceived\\b.{0,60}\\b(?:credit\\s*card|card\\s+(?:xx|ending|no))"),
            Regex("\\breceived\\s+(?:your\\s+)?payment\\b.{0,60}\\bcredit\\s*card\\b"),
            Regex("\\bthank you for (?:your |the )?payment\\b.{0,80}\\bcredit\\s*card\\b"),
            // Bank side: "towards Credit Card payment", "BillDesk HDFC CC payment", paying through CRED
            Regex("\\btowards\\s+(?:your\\s+)?credit\\s*card\\b"),
            Regex("\\b(?:credit\\s*card|cc)\\s+(?:bill\\s+)?payment\\b"),
            Regex("\\bto\\s+cred(?:\\s+club)?\\b|@cred\\b|\\bcred\\.club\\b")
        )
        val UPI_REGEX = Regex("\\b(?:upi|vpa|phonepe|gpay|google pay|paytm|bhim|@ybl|@okaxis|@okhdfcbank|@okicici|@oksbi|@ibl|@axl)\\b")
        val UPI_HANDLE_REGEX = Regex("([a-zA-Z0-9._-]{2,40}@[a-zA-Z]{2,20})")
        val SENT_TO_REGEX = Regex("\\bsent\\b.*\\bto\\b")
        val UPI_RRN_REGEX = Regex("\\bref(?:\\s*no)?\\.?\\s*[:#\\-]?\\s*\\d{12}\\b")
        val BANK_TRANSFER_REGEX = Regex("\\b(?:neft|imps|rtgs)\\b")

        val AMOUNT_PATTERNS = listOf(
            Regex("(?:Rs\\.?|INR|₹)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE),
            Regex("(?:debited|credited|spent|paid|sent|received|by|for|of)\\s+(?:Rs\\.?|INR|₹)?\\s*([0-9][0-9,]*\\.[0-9]{1,2})", RegexOption.IGNORE_CASE),
            Regex("(?:debited|credited|spent|paid|sent|received)\\s+(?:by|for|of|with)\\s+([0-9][0-9,]*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE)
        )

        val LAST4_PATTERNS = listOf(
            Regex("(?:a/c|ac|acct|account|card)\\s*(?:no\\.?|number|ending(?:\\s+with|\\s+in)?)?\\s*[:\\-]?\\s*[xX*#•]*([0-9]{3,6})", RegexOption.IGNORE_CASE),
            Regex("\\b(?:xx|x|\\*\\*?)([0-9]{4})\\b", RegexOption.IGNORE_CASE),
            Regex("\\bending\\s+(?:with\\s+|in\\s+)?([0-9]{4})\\b", RegexOption.IGNORE_CASE)
        )

        val REF_ID_PATTERNS = listOf(
            Regex("(?:UPI\\s*(?:Ref(?:\\s*No\\.?|erence)?|Txn)?|Ref(?:\\s*No\\.?|erence)?|UTR|RRN|Txn\\s*ID)\\s*[:#\\-\\s]?\\s*([A-Za-z0-9]{6,22})", RegexOption.IGNORE_CASE),
            Regex("\\bUPI:([0-9]{8,20})\\b", RegexOption.IGNORE_CASE)
        )

        val MERCHANT_PATTERNS = listOf(
            Regex("\\bat\\s+([A-Za-z0-9&'.,/\\- ]{2,40}?)(?=\\s+(?:on|via|using|from|ref|utr|avl|bal|not|if\\s+not|\\.|$))", RegexOption.IGNORE_CASE),
            Regex("\\b(?:trf\\s+to|transfer\\s+to|paid\\s+to|sent\\s+to)\\s+([A-Za-z0-9@&'._\\- ]{2,40}?)(?=\\s+(?:on|via|ref|utr|upi|from|\\.|$))", RegexOption.IGNORE_CASE),
            Regex("\\bto\\s+([A-Za-z0-9@&'._\\- ]{2,40}?)(?=\\s+(?:on|via|ref|utr|upi|from|\\.|$))", RegexOption.IGNORE_CASE),
            Regex("\\bfrom\\s+([A-Za-z0-9@&'._\\- ]{2,40}?)(?=\\s+(?:on|via|ref|utr|upi|to|into|\\.|$))", RegexOption.IGNORE_CASE),
            Regex(";\\s*([A-Za-z0-9&'._\\- ]{2,35}?)\\s+credited", RegexOption.IGNORE_CASE),
            Regex("\\bInfo\\s*[:\\-]\\s*([A-Za-z0-9/&'._\\- ]{2,40}?)(?=\\s*(?:\\.|$|Avl|Bal))", RegexOption.IGNORE_CASE)
        )

        val SENDER_CODE_REGEX = Regex("^[A-Z]{2}-([A-Z0-9]+)(?:-[A-Z])?$")

        val BANK_KEYWORDS: List<Pair<String, List<String>>> = listOf(
            "HDFC" to listOf("HDFCBK", "HDFC BANK", "HDFC", "HDFCCC"),
            "SBI" to listOf("SBIBNK", "SBIINB", "SBIUPI", "SBICRD", "SBI CARD", "STATE BANK", "SBI"),
            "ICICI" to listOf("ICICIB", "ICICI BANK", "ICICI", "ICICIC"),
            "Axis" to listOf("AXISBK", "AXIS BANK", "AXIS"),
            "Kotak" to listOf("KOTAKB", "KOTAK BANK", "KOTAK", "KMB"),
            "IDFC FIRST" to listOf("IDFCFB", "IDFC FIRST", "IDFC"),
            "IndusInd" to listOf("INDUSB", "INDUSIND"),
            "PNB" to listOf("PNBSMS", "PUNJAB NATIONAL", "PNB"),
            "Bank of Baroda" to listOf("BOBTXN", "BOBSMS", "BANK OF BARODA", "BARODA"),
            "Yes Bank" to listOf("YESBNK", "YES BANK"),
            "Canara" to listOf("CANBNK", "CANARA"),
            "Federal" to listOf("FEDBNK", "FEDERAL BANK"),
            "Union Bank" to listOf("UNIONB", "UNION BANK"),
            "RBL" to listOf("RBLBNK", "RBL BANK", "RBL"),
            "OneCard" to listOf("ONECARD", "FPLTECH"),
            "Amex" to listOf("AMEX", "AMERICAN EXPRESS"),
            "AU Bank" to listOf("AUBANK", "AU SMALL"),
            "Bandhan" to listOf("BANDHN", "BANDHAN"),
            "HSBC" to listOf("HSBC"),
            "Standard Chartered" to listOf("SCBANK", "STANBIC", "STANCHART"),
            "Citi" to listOf("CITIBK", "CITIBANK"),
            "Paytm" to listOf("PAYTMB", "PAYTM"),
            "Jupiter" to listOf("JUPITR", "JUPITER"),
            "Slice" to listOf("SLICE")
        )
    }
}
