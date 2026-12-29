package com.rupeeledger.app.domain.model

enum class TransactionCategory(val label: String, val isIncomeDefault: Boolean = false) {
    FOOD("Food & Dining"),
    GROCERIES("Groceries"),
    TRAVEL("Travel & Fuel"),
    SHOPPING("Shopping"),
    BILLS("Bills & Utilities"),
    ENTERTAINMENT("Entertainment"),
    HEALTH("Healthcare"),
    TRANSFER("Transfer"),
    ATM("ATM / Cash"),
    INVESTMENT("Investments"),
    SALARY("Salary", isIncomeDefault = true),
    REFUND("Refund", isIncomeDefault = true),
    CASHBACK("Cashback", isIncomeDefault = true),
    OTHER("Other");

    companion object {
        fun fromNameOrDefault(value: String?): TransactionCategory =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OTHER
    }
}
