package com.rupeeledger.app.data.sms

import com.rupeeledger.app.domain.model.PaymentMode
import com.rupeeledger.app.domain.model.TransactionCategory
import com.rupeeledger.app.domain.model.TransactionType

object CategoryClassifier {

    fun classify(
        merchant: String,
        rawBody: String,
        type: TransactionType,
        mode: PaymentMode
    ): TransactionCategory {
        val haystack = "$merchant $rawBody".lowercase()

        if (type == TransactionType.CREDIT) {
            return when {
                CASHBACK_MATCHER.containsMatchIn(haystack) -> TransactionCategory.CASHBACK
                REFUND_MATCHER.containsMatchIn(haystack) -> TransactionCategory.REFUND
                SALARY_MATCHER.containsMatchIn(haystack) -> TransactionCategory.SALARY
                INVESTMENT_MATCHER.containsMatchIn(haystack) -> TransactionCategory.INVESTMENT
                else -> TransactionCategory.TRANSFER
            }
        }

        return when {
            ATM_MATCHER.containsMatchIn(haystack) -> TransactionCategory.ATM
            FOOD_MATCHER.containsMatchIn(haystack) -> TransactionCategory.FOOD
            GROCERY_MATCHER.containsMatchIn(haystack) -> TransactionCategory.GROCERIES
            TRAVEL_MATCHER.containsMatchIn(haystack) -> TransactionCategory.TRAVEL
            SHOPPING_MATCHER.containsMatchIn(haystack) -> TransactionCategory.SHOPPING
            BILLS_MATCHER.containsMatchIn(haystack) -> TransactionCategory.BILLS
            ENTERTAINMENT_MATCHER.containsMatchIn(haystack) -> TransactionCategory.ENTERTAINMENT
            HEALTH_MATCHER.containsMatchIn(haystack) -> TransactionCategory.HEALTH
            INVESTMENT_MATCHER.containsMatchIn(haystack) -> TransactionCategory.INVESTMENT
            mode == PaymentMode.UPI -> TransactionCategory.TRANSFER
            else -> TransactionCategory.OTHER
        }
    }

    /**
     * Builds a single precompiled, case-insensitive regex that matches any of the given keywords
     * only at word boundaries. This prevents substring false positives such as "cred" inside
     * "credit", "emi" inside "chemist", "gas" inside "Vegas", or "lab" inside "label".
     * Keywords may contain spaces (e.g. "cash back") or literal "." (e.g. "cult.fit"); each is
     * escaped so only the \b anchors at the start and end of the keyword are special.
     */
    private fun List<String>.boundaryMatcher(): Regex {
        val alternation = joinToString("|") { Regex.escape(it.trim()) }
        return Regex("\\b(?:$alternation)\\b", RegexOption.IGNORE_CASE)
    }

    private val CASHBACK_KEYWORDS = listOf("cashback", "cash back", "reward", "supercoin", "bonus")
    private val REFUND_KEYWORDS = listOf("refund", "reversal", "reversed", "returned", "chargeback")
    private val SALARY_KEYWORDS = listOf("salary", "payroll", "neft cr", "sal cr", "stipend", "dividend", "interest credited")

    private val ATM_KEYWORDS = listOf("atm", "cash withdrawal", "wdl", "cash wdl", "cardless cash")
    private val FOOD_KEYWORDS = listOf(
        "swiggy", "zomato", "dominos", "pizza", "mcdonald", "kfc", "starbucks", "cafe",
        "coffee", "chai", "restaurant", "dining", "bakery", "eats", "burger", "biryani", "subway"
    )
    private val GROCERY_KEYWORDS = listOf(
        "blinkit", "zepto", "instamart", "bigbasket", "dmart", "reliance fresh", "jiomart",
        "supermarket", "grocery", "grofers", "milk", "vegetables", "bbdaily", "more retail"
    )
    private val TRAVEL_KEYWORDS = listOf(
        "uber", "ola", "rapido", "irctc", "makemytrip", "mmt", "goibibo", "indigo", "air india",
        "vistara", "redbus", "metro", "metros", "fastag", "fuel", "petrol", "diesel", "hpcl", "bpcl",
        "iocl", "shell", "toll", "namma yatri", "blusmart", "cleartrip", "yatra"
    )
    private val SHOPPING_KEYWORDS = listOf(
        "amazon", "flipkart", "myntra", "ajio", "meesho", "nykaa", "tata cliq", "croma",
        "reliance digital", "decathlon", "ikea", "apple", "lifestyle", "westside", "zudio", "uniqlo"
    )
    private val BILLS_KEYWORDS = listOf(
        "electricity", "power", "bescom", "tata power", "adani", "gas", "broadband", "jiofiber",
        "airtel", "vodafone", "vi", "bsnl", "recharge", "billdesk", "water", "insurance", "lic",
        "emi", "rent", "maintenance", "cred", "postpaid", "dth", "tataplay", "municipal"
    )
    private val ENTERTAINMENT_KEYWORDS = listOf(
        "netflix", "prime video", "hotstar", "disney", "spotify", "youtube", "bookmyshow",
        "pvr", "inox", "sony liv", "zee5", "jiosaavn", "steam", "playstation", "cinema"
    )
    private val HEALTH_KEYWORDS = listOf(
        "apollo", "1mg", "pharmeasy", "netmeds", "medplus", "hospital", "clinic", "pharmacy",
        "diagnostic", "lab", "labs", "doctor", "health", "practo", "cult.fit", "gym"
    )
    private val INVESTMENT_KEYWORDS = listOf(
        "zerodha", "groww", "upstox", "kuvera", "coin", "mutual fund", "sip", "ppf", "nps",
        "cams", "kfintech", "angel one", "indmoney", "smallcase", "iccl", "clearing corp"
    )

    // Precompiled once; declared after the keyword lists they consume (object init is top-down).
    private val CASHBACK_MATCHER = CASHBACK_KEYWORDS.boundaryMatcher()
    private val REFUND_MATCHER = REFUND_KEYWORDS.boundaryMatcher()
    private val SALARY_MATCHER = SALARY_KEYWORDS.boundaryMatcher()
    private val ATM_MATCHER = ATM_KEYWORDS.boundaryMatcher()
    private val FOOD_MATCHER = FOOD_KEYWORDS.boundaryMatcher()
    private val GROCERY_MATCHER = GROCERY_KEYWORDS.boundaryMatcher()
    private val TRAVEL_MATCHER = TRAVEL_KEYWORDS.boundaryMatcher()
    private val SHOPPING_MATCHER = SHOPPING_KEYWORDS.boundaryMatcher()
    private val BILLS_MATCHER = BILLS_KEYWORDS.boundaryMatcher()
    private val ENTERTAINMENT_MATCHER = ENTERTAINMENT_KEYWORDS.boundaryMatcher()
    private val HEALTH_MATCHER = HEALTH_KEYWORDS.boundaryMatcher()
    private val INVESTMENT_MATCHER = INVESTMENT_KEYWORDS.boundaryMatcher()
}
