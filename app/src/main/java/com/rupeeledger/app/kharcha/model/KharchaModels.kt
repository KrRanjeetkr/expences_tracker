package com.rupeeledger.app.kharcha.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.rupeeledger.app.ui.theme.KharchaColors

enum class TxType(val id: String, val label: String) {
    EXPENSE("expense", "Expense"),
    INCOME("income", "Income");

    companion object {
        fun fromId(id: String?): TxType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: EXPENSE
    }
}

enum class KharchaPaymentMethod(
    val id: String,
    val label: String,
    val chartColor: Color,
    /** Source logo shown next to the amount: bank for UPI/net banking, card for cards, etc. */
    val icon: ImageVector,
    /** Fits a small chip where five methods share one row. */
    val shortLabel: String = label
) {
    UPI("upi", "UPI", KharchaColors.PayUpi, Icons.Rounded.AccountBalanceWallet),
    CREDIT_CARD("credit_card", "Credit card", KharchaColors.PayCreditCard, Icons.Rounded.CreditCard, "Credit"),
    // Kept id "card": entries saved before credit cards were split out were debit-card or unknown card spends.
    CARD("card", "Debit card", KharchaColors.PayCard, Icons.Rounded.CreditCard, "Debit"),
    CASH("cash", "Cash", KharchaColors.PayCash, Icons.Rounded.Payments),
    NETBANKING("netbanking", "Net banking", KharchaColors.PayNetBanking, Icons.Rounded.AccountBalance, "Net");

    companion object {
        fun fromId(id: String?): KharchaPaymentMethod =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: UPI
    }
}

/**
 * Exact categories & colours from Kharcha BUILD_SPEC.md §3.2.
 * Note donut/pie draw order rule: Food, Shopping, Bills, Transport, Entertainment.
 */
enum class KharchaCategory(
    val id: String,
    val displayName: String,
    val shortName: String,
    val type: TxType,
    val tint: Color,
    val ink: Color,
    val chartColor: Color,
    val icon: ImageVector
) {
    FOOD("food", "Food", "Food", TxType.EXPENSE, KharchaColors.FoodTint, KharchaColors.FoodInk, KharchaColors.FoodChart, Icons.Rounded.Restaurant),
    TRANSPORT("transport", "Transport", "Travel", TxType.EXPENSE, KharchaColors.TransportTint, KharchaColors.TransportInk, KharchaColors.TransportChart, Icons.Rounded.DirectionsBus),
    SHOPPING("shopping", "Shopping", "Shopping", TxType.EXPENSE, KharchaColors.ShoppingTint, KharchaColors.ShoppingInk, KharchaColors.ShoppingChart, Icons.Rounded.ShoppingBag),
    BILLS("bills", "Bills", "Bills", TxType.EXPENSE, KharchaColors.BillsTint, KharchaColors.BillsInk, KharchaColors.BillsChart, Icons.Rounded.ElectricBolt),
    ENTERTAINMENT("entertainment", "Entertainment", "Fun", TxType.EXPENSE, KharchaColors.FunTint, KharchaColors.FunInk, KharchaColors.FunChart, Icons.Rounded.ConfirmationNumber),
    HEALTH("health", "Health", "Health", TxType.EXPENSE, KharchaColors.HealthTint, KharchaColors.HealthInk, KharchaColors.HealthChart, Icons.Rounded.Favorite),

    SALARY("salary", "Salary", "Salary", TxType.INCOME, KharchaColors.SalaryTint, KharchaColors.SalaryInk, KharchaColors.Income, Icons.Rounded.Wallet),
    FREELANCE("freelance", "Freelance", "Freelance", TxType.INCOME, KharchaColors.FreelanceTint, KharchaColors.FreelanceInk, KharchaColors.TransportChart, Icons.Rounded.Edit),
    REFUND("refund", "Refund", "Refund", TxType.INCOME, KharchaColors.RefundTint, KharchaColors.RefundInk, KharchaColors.FoodChart, Icons.Rounded.Replay);

    companion object {
        val expenseCategories = listOf(FOOD, TRANSPORT, SHOPPING, BILLS, ENTERTAINMENT, HEALTH)
        val incomeCategories = listOf(SALARY, FREELANCE, REFUND)
        // Strict donut/pie order rule (§3.2) so blue and purple never touch
        val chartOrder = listOf(FOOD, SHOPPING, BILLS, TRANSPORT, ENTERTAINMENT, HEALTH)

        fun fromId(id: String?): KharchaCategory =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FOOD

        fun forType(type: TxType): List<KharchaCategory> =
            if (type == TxType.EXPENSE) expenseCategories else incomeCategories
    }
}

enum class StatsChartType(val id: String, val label: String) {
    PULSE("pulse", "Pulse"),
    LINE("line", "Line"),
    BAR("bar", "Bar"),
    AREA("area", "Area"),
    DONUT("donut", "Donut"),
    PIE("pie", "Pie"),
    CALENDAR("calendar", "Days");

    companion object {
        fun fromId(id: String?): StatsChartType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: LINE
    }
}

enum class StatsPeriod(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year")
}

data class KharchaTransaction(
    val id: String,
    val type: TxType,
    val title: String,
    val categoryId: String,
    val amount: Double,
    val currency: String = "INR",
    val paymentMethod: KharchaPaymentMethod = KharchaPaymentMethod.UPI,
    val timestampMillis: Long,
    val note: String = "",
    val receiptUri: String? = null,
    val recurringId: String? = null,
    val smsHash: String? = null
) {
    val category: KharchaCategory get() = KharchaCategory.fromId(categoryId)
}

data class KharchaBudget(
    val id: String,
    val categoryId: String,
    val month: String, // YYYY-MM
    val limit: Double
) {
    val category: KharchaCategory get() = KharchaCategory.fromId(categoryId)
}

data class MonthSummary(
    val month: String, // YYYY-MM
    val income: Double,
    val expenses: Double,
    val note: String? = null,
    val spentByDay22: Double? = null
)

data class RecurringItem(
    val id: String,
    val title: String,
    val categoryId: String,
    val amount: Double,
    val dayOfMonth: Int,
    val type: TxType = TxType.EXPENSE
) {
    val category: KharchaCategory get() = KharchaCategory.fromId(categoryId)
}

data class KharchaSettings(
    val userName: String = "Aarav Sharma",
    val userEmail: String = "aarav.sharma@email.com",
    val currency: String = "INR",
    val monthlyBudget: Double = 60_000.0,
    val dailyReminder: Boolean = true,
    /** Sunday 9:30 PM notification with the week's spending. */
    val weeklySummary: Boolean = true,
    /** 1st of the month, 10 AM: last month's income, spending and savings. */
    val monthlySummary: Boolean = true,
    /** "Not now" was chosen on the SMS disclosure: don't open it by itself again on launch. */
    val smsPromptDismissed: Boolean = false,
    val reminderTime: String = "21:00",
    val darkMode: Boolean = false,
    val appLock: Boolean = false,
    val statsChartType: StatsChartType = StatsChartType.LINE,
    val hasOnboarded: Boolean = false,
    val seedLoaded: Boolean = false,
    val hasUnreadNotification: Boolean = true,
    /** Signed-in Google account; empty = signed out (the login page is shown). */
    val googleEmail: String = "",
    /** User chose "Skip for now": use the app locally, without Google sign-in or Drive backup. */
    val skippedSignIn: Boolean = false,
    /** When the last Google Drive backup finished (epoch millis), 0 = never. */
    val lastBackupAt: Long = 0L,
    /** Last backup problem to show in Profile, empty when the last backup worked. */
    val backupError: String = "",
    /** Notify after a payment once this month's spending passes [spendAlertPercent]% of income. */
    val spendAlert: Boolean = true,
    val spendAlertPercent: Int = 70
) {
    val firstName: String
        get() = userName.trim().substringBefore(" ").ifBlank { "Friend" }

    val initials: String
        get() {
            val parts = userName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                parts.isEmpty() -> "KH"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> "${parts[0].first()}${parts[1].first()}".uppercase()
            }
        }
}
