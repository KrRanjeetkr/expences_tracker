package com.rupeeledger.app.domain.model

enum class PaymentMode(val label: String) {
    UPI("UPI"),
    CREDIT_CARD("Credit Card"),
    DEBIT_CARD("Debit Card"),
    BANK_ACCOUNT("Bank"),
    MANUAL_CASH("Cash")
}
