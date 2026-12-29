package com.rupeeledger.app.domain.model

data class Transaction(
    val id: Long = 0L,
    val smsHash: String,
    val amount: Double,
    val type: TransactionType,
    val paymentMode: PaymentMode,
    val category: TransactionCategory,
    val merchant: String,
    val bankName: String?,
    val accountLast4: String?,
    val upiId: String?,
    val referenceId: String?,
    val timestampMillis: Long,
    val rawSmsBody: String?,
    val senderAddress: String?,
    val note: String? = null,
    val isManual: Boolean = false
) {
    val accountKey: String
        get() = when {
            paymentMode == PaymentMode.MANUAL_CASH -> "CASH"
            !accountLast4.isNullOrBlank() && paymentMode == PaymentMode.CREDIT_CARD ->
                "CC|${bankName.orEmpty().uppercase()}|$accountLast4"
            !accountLast4.isNullOrBlank() ->
                "BANK|${bankName.orEmpty().uppercase()}|$accountLast4"
            paymentMode == PaymentMode.UPI && !upiId.isNullOrBlank() ->
                "UPI|${upiId.lowercase()}"
            paymentMode == PaymentMode.UPI -> "UPI|${bankName.orEmpty().uppercase()}"
            paymentMode == PaymentMode.CREDIT_CARD -> "CC|${bankName.orEmpty().uppercase()}"
            else -> "BANK|${bankName.orEmpty().uppercase()}"
        }

    val displayAccountLabel: String
        get() = when {
            paymentMode == PaymentMode.MANUAL_CASH -> "Cash / Manual"
            paymentMode == PaymentMode.CREDIT_CARD && !accountLast4.isNullOrBlank() -> {
                val bank = bankName?.takeIf { it.isNotBlank() } ?: "Credit Card"
                "$bank Card XX$accountLast4"
            }
            paymentMode == PaymentMode.CREDIT_CARD -> {
                val bank = bankName?.takeIf { it.isNotBlank() } ?: "Credit Card"
                "$bank Card"
            }
            !accountLast4.isNullOrBlank() -> {
                val bank = bankName?.takeIf { it.isNotBlank() } ?: "Bank"
                "$bank A/c XX$accountLast4"
            }
            paymentMode == PaymentMode.UPI && !upiId.isNullOrBlank() -> upiId
            paymentMode == PaymentMode.UPI -> {
                val bank = bankName?.takeIf { it.isNotBlank() }
                if (bank != null) "$bank UPI" else "UPI Account"
            }
            else -> bankName?.takeIf { it.isNotBlank() } ?: "Bank Account"
        }
}
