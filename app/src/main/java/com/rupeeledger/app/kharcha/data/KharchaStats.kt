package com.rupeeledger.app.kharcha.data

import com.rupeeledger.app.kharcha.model.KharchaBudget
import com.rupeeledger.app.kharcha.model.KharchaCategory
import com.rupeeledger.app.kharcha.model.KharchaPaymentMethod
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.MonthSummary
import com.rupeeledger.app.kharcha.model.StatsPeriod
import com.rupeeledger.app.kharcha.model.TxType
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

data class CategoryShare(
    val category: KharchaCategory,
    val amount: Double,
    val pct: Int
)

data class BudgetCardStats(
    val budget: KharchaBudget,
    val spent: Double,
    val usedPct: Int,
    val isOver: Boolean,
    val overBy: Double
)

data class PaymentSplitItem(
    val method: KharchaPaymentMethod,
    val amount: Double,
    val pct: Int,
    val count: Int
)

data class TopSpendItem(
    val title: String,
    val amount: Double,
    val ratio: Float
)

data class MonthFlowPoint(
    val yearMonth: YearMonth,
    val label: String,
    val income: Double,
    val expenses: Double,
    val note: String? = null
)

data class MonthStatsSnapshot(
    val month: YearMonth,
    val today: LocalDate,
    val lastDayShown: Int,
    val daysInMonth: Int,
    val spent: Double,
    val income: Double,
    val saved: Double,
    val savingsRate: Int,
    val budget: Double,
    val budgetUsedPct: Int,
    val left: Double,
    val isOverBudget: Boolean,
    val daysLeft: Int,
    val safePerDay: Double,
    val evenPace: Double,
    val paceDiff: Int, // positive = under, negative = over
    val vsLastMonth: Double?, // positive = less than last month, negative = more
    val lastMonthName: String,
    val biggestCategory: KharchaCategory?,
    val dailyTotals: List<Double>, // index 0 = day 1
    val dailyMax: Double,
    val dailyMaxDay: Int,
    val yAxisMax: Double,
    val cumulativeSpend: List<Double>,
    val categoryShares: List<CategoryShare>,
    val paymentSplit: List<PaymentSplitItem>,
    val paymentCount: Int,
    val topSpends: List<TopSpendItem>,
    val sixMonthHistory: List<MonthFlowPoint>,
    val period: StatsPeriod = StatsPeriod.MONTH,
    // One short label per dailyTotals bucket (weekday for WEEK, month for YEAR). Empty for MONTH.
    val bucketLabels: List<String> = emptyList()
)

/**
 * Pure derived calculation functions matching Kharcha BUILD_SPEC.md §7.
 */
object KharchaStats {

    fun computeMonthSnapshot(
        allTransactions: List<KharchaTransaction>,
        monthHistory: List<MonthSummary>,
        month: YearMonth,
        today: LocalDate,
        monthlyBudget: Double,
        zoneId: ZoneId = ZoneId.of("Asia/Kolkata")
    ): MonthStatsSnapshot {
        val monthTxns = allTransactions.filter {
            YearMonth.from(KharchaFormatters.toLocalDate(it.timestampMillis, zoneId)) == month
        }
        val expenses = monthTxns.filter { it.type == TxType.EXPENSE }
        val incomes = monthTxns.filter { it.type == TxType.INCOME }

        val spent = expenses.sumOf { it.amount }
        val income = incomes.sumOf { it.amount }
        val saved = income - spent
        val savingsRate = if (income > 0.0) ((saved / income) * 100.0).roundToInt() else 0
        val budgetUsedPct = if (monthlyBudget > 0.0) ((spent / monthlyBudget) * 100.0).roundToInt() else 0
        val left = monthlyBudget - spent
        val isOverBudget = spent > monthlyBudget && monthlyBudget > 0.0

        val daysInMonth = month.lengthOfMonth()
        val isCurrentMonth = YearMonth.from(today) == month
        val isFutureMonth = month.isAfter(YearMonth.from(today))
        val lastDayShown = when {
            isCurrentMonth -> today.dayOfMonth.coerceIn(1, daysInMonth)
            isFutureMonth -> 1
            else -> daysInMonth
        }
        val daysLeft = if (isCurrentMonth) (daysInMonth - today.dayOfMonth).coerceAtLeast(0) else 0
        val safePerDay = if (left > 0.0 && daysLeft > 0) floor(left / daysLeft) else 0.0

        val evenPace = monthlyBudget * (lastDayShown.toDouble() / daysInMonth.toDouble())
        val paceDiff = (evenPace - spent).roundToInt()

        // Daily totals 1..lastDayShown
        val byDay = expenses.groupBy { KharchaFormatters.toLocalDate(it.timestampMillis, zoneId).dayOfMonth }
        val dailyTotals = (1..lastDayShown).map { d -> byDay[d].orEmpty().sumOf { it.amount } }
        val dailyMax = dailyTotals.maxOrNull() ?: 0.0
        val dailyMaxDay = if (dailyTotals.isNotEmpty()) {
            dailyTotals.indexOfFirst { it == dailyMax }.coerceAtLeast(0) + 1
        } else {
            1
        }
        val yAxisMax = niceRoundUp(dailyMax)

        var running = 0.0
        val cumulativeSpend = dailyTotals.map {
            running += it
            running
        }

        // Category shares in exact chart order (§3.2), rounded to sum to 100
        val catSums = KharchaCategory.chartOrder.mapNotNull { cat ->
            val sum = expenses.filter { it.categoryId == cat.id }.sumOf { it.amount }
            if (sum > 0.0) cat to sum else null
        }
        val categoryShares = computeBalancedShares(catSums, spent)
        val biggestCategory = catSums.maxByOrNull { it.second }?.first

        // Payment split computed from expenses
        val paymentRaw = KharchaPaymentMethod.entries.mapNotNull { method ->
            val list = expenses.filter { it.paymentMethod == method }
            if (list.isNotEmpty()) Triple(method, list.sumOf { it.amount }, list.size) else null
        }.sortedByDescending { it.second }
        val paymentPcts = balancePercentages(paymentRaw.map { it.second }, spent)
        val paymentSplit = paymentRaw.mapIndexed { idx, (method, amount, count) ->
            PaymentSplitItem(method = method, amount = amount, pct = paymentPcts.getOrElse(idx) { 0 }, count = count)
        }

        // Top 5 transaction titles by total spent
        val topGroups = expenses
            .groupBy { it.title.trim().ifBlank { it.category.displayName } }
            .map { (title, list) -> title to list.sumOf { it.amount } }
            .sortedByDescending { it.second }
            .take(5)
        val maxTop = topGroups.firstOrNull()?.second?.takeIf { it > 0.0 } ?: 1.0
        val topSpends = topGroups.map { (title, amt) ->
            TopSpendItem(title = title, amount = amt, ratio = (amt / maxTop).toFloat().coerceIn(0f, 1f))
        }

        // Compare vs previous month by same day
        val prevMonth = month.minusMonths(1)
        val prevHistory = monthHistory.firstOrNull { it.month == prevMonth.toString() }
        val prevTxnsByDay = allTransactions.filter {
            val d = KharchaFormatters.toLocalDate(it.timestampMillis, zoneId)
            it.type == TxType.EXPENSE && YearMonth.from(d) == prevMonth && d.dayOfMonth <= lastDayShown
        }.sumOf { it.amount }
        val prevCompare = when {
            prevTxnsByDay > 0.0 -> prevTxnsByDay
            prevHistory?.spentByDay22 != null && lastDayShown >= 22 -> prevHistory.spentByDay22
            prevHistory != null -> prevHistory.expenses * (lastDayShown.toDouble() / prevMonth.lengthOfMonth())
            else -> null
        }
        val vsLastMonth = prevCompare?.let { it - spent }

        // 6-month history ending at selected month
        val months6 = (5 downTo 0).map { month.minusMonths(it.toLong()) }
        val sixMonthHistory = months6.map { ym ->
            val ymStr = ym.toString()
            val txInMonth = allTransactions.filter {
                YearMonth.from(KharchaFormatters.toLocalDate(it.timestampMillis, zoneId)) == ym
            }
            val hist = monthHistory.firstOrNull { it.month == ymStr }
            val inc = if (txInMonth.isNotEmpty() || ym == month) {
                txInMonth.filter { it.type == TxType.INCOME }.sumOf { it.amount }
            } else {
                hist?.income ?: 0.0
            }
            val exp = if (txInMonth.isNotEmpty() || ym == month) {
                txInMonth.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
            } else {
                hist?.expenses ?: 0.0
            }
            MonthFlowPoint(
                yearMonth = ym,
                label = KharchaFormatters.formatMonthShort(ym),
                income = inc,
                expenses = exp,
                note = hist?.note
            )
        }

        return MonthStatsSnapshot(
            month = month,
            today = today,
            lastDayShown = lastDayShown,
            daysInMonth = daysInMonth,
            spent = spent,
            income = income,
            saved = saved,
            savingsRate = savingsRate,
            budget = monthlyBudget,
            budgetUsedPct = budgetUsedPct,
            left = left,
            isOverBudget = isOverBudget,
            daysLeft = daysLeft,
            safePerDay = safePerDay,
            evenPace = evenPace,
            paceDiff = paceDiff,
            vsLastMonth = vsLastMonth,
            lastMonthName = KharchaFormatters.formatFullMonth(prevMonth),
            biggestCategory = biggestCategory,
            dailyTotals = dailyTotals,
            dailyMax = dailyMax,
            dailyMaxDay = dailyMaxDay,
            yAxisMax = yAxisMax,
            cumulativeSpend = cumulativeSpend,
            categoryShares = categoryShares,
            paymentSplit = paymentSplit,
            paymentCount = expenses.size,
            topSpends = topSpends,
            sixMonthHistory = sixMonthHistory
        )
    }

    private val weekdayFmt = java.time.format.DateTimeFormatter.ofPattern("EEE", java.util.Locale.ENGLISH)

    /**
     * Period-aware snapshot for the Stats screen (Week / Month / Year).
     * MONTH reuses computeMonthSnapshot unchanged; WEEK and YEAR re-scope every aggregate.
     */
    fun computeStatsSnapshot(
        period: StatsPeriod,
        allTransactions: List<KharchaTransaction>,
        monthHistory: List<MonthSummary>,
        month: YearMonth,
        today: LocalDate,
        monthlyBudget: Double,
        zoneId: ZoneId = ZoneId.of("Asia/Kolkata")
    ): MonthStatsSnapshot = when (period) {
        StatsPeriod.MONTH -> {
            val base = computeMonthSnapshot(allTransactions, monthHistory, month, today, monthlyBudget, zoneId)
            base.copy(
                period = StatsPeriod.MONTH,
                bucketLabels = (1..base.lastDayShown).map { it.toString() }
            )
        }
        StatsPeriod.WEEK -> computeWeekSnapshot(allTransactions, monthHistory, month, today, monthlyBudget, zoneId)
        StatsPeriod.YEAR -> computeYearSnapshot(allTransactions, monthHistory, month, today, monthlyBudget, zoneId)
    }

    private fun computeWeekSnapshot(
        all: List<KharchaTransaction>,
        monthHistory: List<MonthSummary>,
        month: YearMonth,
        today: LocalDate,
        monthlyBudget: Double,
        zoneId: ZoneId
    ): MonthStatsSnapshot {
        // Trailing 7 days ending at today (current month) or the month's last day (past month).
        val anchor = if (YearMonth.from(today) == month) today else month.atEndOfMonth()
        val days = (6 downTo 0).map { anchor.minusDays(it.toLong()) }
        val startMillis = days.first().atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endExclusive = days.last().plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()

        val inWindow = all.filter { it.timestampMillis in startMillis until endExclusive }
        val byDay = inWindow.filter { it.type == TxType.EXPENSE }
            .groupBy { KharchaFormatters.toLocalDate(it.timestampMillis, zoneId) }
        val bucketTotals = days.map { d -> byDay[d].orEmpty().sumOf { it.amount } }
        val bucketLabels = days.map { it.format(weekdayFmt) }

        val prevStartMillis = days.first().minusDays(7).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val prevComparable = all.filter {
            it.type == TxType.EXPENSE && it.timestampMillis in prevStartMillis until startMillis
        }.sumOf { it.amount }

        val weeklyBudget = monthlyBudget * 7.0 / anchor.lengthOfMonth()

        return buildPeriodSnapshot(
            period = StatsPeriod.WEEK,
            month = month,
            today = today,
            periodTxns = inWindow,
            bucketTotals = bucketTotals,
            bucketLabels = bucketLabels,
            periodBudget = weeklyBudget,
            elapsedBuckets = 7,
            totalBuckets = 7,
            bucketsLeft = 0,
            prevComparable = prevComparable.takeIf { it > 0.0 },
            prevLabel = "the previous week",
            sixMonthHistory = sixMonthHistoryEndingAt(month, all, monthHistory, zoneId)
        )
    }

    private fun computeYearSnapshot(
        all: List<KharchaTransaction>,
        monthHistory: List<MonthSummary>,
        month: YearMonth,
        today: LocalDate,
        monthlyBudget: Double,
        zoneId: ZoneId
    ): MonthStatsSnapshot {
        val year = month.year
        val months = (1..12).map { YearMonth.of(year, it) }
        val startMillis = months.first().atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endExclusive = months.last().plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()

        val inWindow = all.filter { it.timestampMillis in startMillis until endExclusive }
        val byMonth = inWindow.filter { it.type == TxType.EXPENSE }
            .groupBy { YearMonth.from(KharchaFormatters.toLocalDate(it.timestampMillis, zoneId)) }
        val bucketTotals = months.map { ym -> byMonth[ym].orEmpty().sumOf { it.amount } }
        val bucketLabels = months.map { KharchaFormatters.formatMonthShort(it) }

        val elapsedMonths = if (today.year == year) today.monthValue else 12

        val prevYearStart = YearMonth.of(year - 1, 1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val prevYearCut = YearMonth.of(year - 1, elapsedMonths).plusMonths(1).atDay(1)
            .atStartOfDay(zoneId).toInstant().toEpochMilli()
        val prevComparable = all.filter {
            it.type == TxType.EXPENSE && it.timestampMillis in prevYearStart until prevYearCut
        }.sumOf { it.amount }

        return buildPeriodSnapshot(
            period = StatsPeriod.YEAR,
            month = month,
            today = today,
            periodTxns = inWindow,
            bucketTotals = bucketTotals,
            bucketLabels = bucketLabels,
            periodBudget = monthlyBudget * 12.0,
            elapsedBuckets = elapsedMonths,
            totalBuckets = 12,
            bucketsLeft = (12 - elapsedMonths).coerceAtLeast(0),
            prevComparable = prevComparable.takeIf { it > 0.0 },
            prevLabel = (year - 1).toString(),
            sixMonthHistory = sixMonthHistoryEndingAt(month, all, monthHistory, zoneId)
        )
    }

    /** Shared aggregate builder for WEEK/YEAR, generic over a list of ordered buckets. */
    private fun buildPeriodSnapshot(
        period: StatsPeriod,
        month: YearMonth,
        today: LocalDate,
        periodTxns: List<KharchaTransaction>,
        bucketTotals: List<Double>,
        bucketLabels: List<String>,
        periodBudget: Double,
        elapsedBuckets: Int,
        totalBuckets: Int,
        bucketsLeft: Int,
        prevComparable: Double?,
        prevLabel: String,
        sixMonthHistory: List<MonthFlowPoint>
    ): MonthStatsSnapshot {
        val expenses = periodTxns.filter { it.type == TxType.EXPENSE }
        val incomes = periodTxns.filter { it.type == TxType.INCOME }
        val spent = expenses.sumOf { it.amount }
        val income = incomes.sumOf { it.amount }
        val saved = income - spent
        val savingsRate = if (income > 0.0) ((saved / income) * 100.0).roundToInt() else 0
        val budgetUsedPct = if (periodBudget > 0.0) ((spent / periodBudget) * 100.0).roundToInt() else 0
        val left = periodBudget - spent
        val isOverBudget = spent > periodBudget && periodBudget > 0.0

        val dailyMax = bucketTotals.maxOrNull() ?: 0.0
        val dailyMaxDay = if (bucketTotals.isNotEmpty()) {
            bucketTotals.indexOfFirst { it == dailyMax }.coerceAtLeast(0) + 1
        } else {
            1
        }
        val yAxisMax = niceRoundUp(dailyMax)
        var running = 0.0
        val cumulativeSpend = bucketTotals.map { running += it; running }

        val catSums = KharchaCategory.chartOrder.mapNotNull { cat ->
            val sum = expenses.filter { it.categoryId == cat.id }.sumOf { it.amount }
            if (sum > 0.0) cat to sum else null
        }
        val categoryShares = computeBalancedShares(catSums, spent)
        val biggestCategory = catSums.maxByOrNull { it.second }?.first

        val paymentRaw = KharchaPaymentMethod.entries.mapNotNull { method ->
            val list = expenses.filter { it.paymentMethod == method }
            if (list.isNotEmpty()) Triple(method, list.sumOf { it.amount }, list.size) else null
        }.sortedByDescending { it.second }
        val paymentPcts = balancePercentages(paymentRaw.map { it.second }, spent)
        val paymentSplit = paymentRaw.mapIndexed { idx, (method, amount, count) ->
            PaymentSplitItem(method = method, amount = amount, pct = paymentPcts.getOrElse(idx) { 0 }, count = count)
        }

        val topGroups = expenses
            .groupBy { it.title.trim().ifBlank { it.category.displayName } }
            .map { (title, list) -> title to list.sumOf { it.amount } }
            .sortedByDescending { it.second }
            .take(5)
        val maxTop = topGroups.firstOrNull()?.second?.takeIf { it > 0.0 } ?: 1.0
        val topSpends = topGroups.map { (title, amt) ->
            TopSpendItem(title = title, amount = amt, ratio = (amt / maxTop).toFloat().coerceIn(0f, 1f))
        }

        val evenPace = periodBudget * (elapsedBuckets.toDouble() / totalBuckets.coerceAtLeast(1))
        val paceDiff = (evenPace - spent).roundToInt()
        val safePerDay = if (left > 0.0 && bucketsLeft > 0) floor(left / bucketsLeft) else 0.0

        return MonthStatsSnapshot(
            month = month,
            today = today,
            lastDayShown = bucketTotals.size,
            daysInMonth = totalBuckets,
            spent = spent,
            income = income,
            saved = saved,
            savingsRate = savingsRate,
            budget = periodBudget,
            budgetUsedPct = budgetUsedPct,
            left = left,
            isOverBudget = isOverBudget,
            daysLeft = bucketsLeft,
            safePerDay = safePerDay,
            evenPace = evenPace,
            paceDiff = paceDiff,
            vsLastMonth = prevComparable?.let { it - spent },
            lastMonthName = prevLabel,
            biggestCategory = biggestCategory,
            dailyTotals = bucketTotals,
            dailyMax = dailyMax,
            dailyMaxDay = dailyMaxDay,
            yAxisMax = yAxisMax,
            cumulativeSpend = cumulativeSpend,
            categoryShares = categoryShares,
            paymentSplit = paymentSplit,
            paymentCount = expenses.size,
            topSpends = topSpends,
            sixMonthHistory = sixMonthHistory,
            period = period,
            bucketLabels = bucketLabels
        )
    }

    private fun sixMonthHistoryEndingAt(
        month: YearMonth,
        all: List<KharchaTransaction>,
        monthHistory: List<MonthSummary>,
        zoneId: ZoneId
    ): List<MonthFlowPoint> {
        val months6 = (5 downTo 0).map { month.minusMonths(it.toLong()) }
        return months6.map { ym ->
            val ymStr = ym.toString()
            val txInMonth = all.filter {
                YearMonth.from(KharchaFormatters.toLocalDate(it.timestampMillis, zoneId)) == ym
            }
            val hist = monthHistory.firstOrNull { it.month == ymStr }
            val inc = if (txInMonth.isNotEmpty() || ym == month) {
                txInMonth.filter { it.type == TxType.INCOME }.sumOf { it.amount }
            } else {
                hist?.income ?: 0.0
            }
            val exp = if (txInMonth.isNotEmpty() || ym == month) {
                txInMonth.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
            } else {
                hist?.expenses ?: 0.0
            }
            MonthFlowPoint(
                yearMonth = ym,
                label = KharchaFormatters.formatMonthShort(ym),
                income = inc,
                expenses = exp,
                note = hist?.note
            )
        }
    }

    /**
     * Sorts over-budget cards first, then by % used descending (§5.6).
     */
    fun computeBudgetCards(
        budgets: List<KharchaBudget>,
        transactions: List<KharchaTransaction>,
        month: YearMonth,
        zoneId: ZoneId = ZoneId.of("Asia/Kolkata")
    ): List<BudgetCardStats> {
        val monthStr = month.toString()
        val expenses = transactions.filter {
            it.type == TxType.EXPENSE &&
                YearMonth.from(KharchaFormatters.toLocalDate(it.timestampMillis, zoneId)) == month
        }
        return budgets
            .filter { it.month == monthStr }
            .map { b ->
                val catSpent = expenses.filter { it.categoryId == b.categoryId }.sumOf { it.amount }
                val usedPct = if (b.limit > 0.0) ((catSpent / b.limit) * 100.0).roundToInt() else 0
                val isOver = catSpent > b.limit && b.limit > 0.0
                BudgetCardStats(
                    budget = b,
                    spent = catSpent,
                    usedPct = usedPct,
                    isOver = isOver,
                    overBy = if (isOver) catSpent - b.limit else 0.0
                )
            }
            .sortedWith(
                compareByDescending<BudgetCardStats> { it.isOver }
                    .thenByDescending { it.usedPct }
            )
    }

    private fun computeBalancedShares(
        catSums: List<Pair<KharchaCategory, Double>>,
        total: Double
    ): List<CategoryShare> {
        if (catSums.isEmpty()) return emptyList()
        val pcts = balancePercentages(catSums.map { it.second }, total)
        return catSums.mapIndexed { idx, (cat, amount) ->
            CategoryShare(category = cat, amount = amount, pct = pcts[idx])
        }
    }

    /**
     * Rounds percentages and adjusts the largest bucket so total is strictly 100 (§7).
     */
    fun balancePercentages(values: List<Double>, total: Double): List<Int> {
        if (values.isEmpty() || total <= 0.0) return values.map { 0 }
        val rounded = values.map { ((it / total) * 100.0).roundToInt() }.toMutableList()
        val diff = 100 - rounded.sum()
        if (diff != 0) {
            val maxIdx = values.indices.maxByOrNull { values[it] } ?: 0
            rounded[maxIdx] = (rounded[maxIdx] + diff).coerceAtLeast(0)
        }
        return rounded
    }

    /** Picks a crisp round axis ceiling above the maximum (4,039 -> 4,500). */
    fun niceRoundUp(maxValue: Double): Double {
        if (maxValue <= 0.0) return 3_000.0
        val step = when {
            maxValue <= 1_500 -> 500.0
            maxValue <= 6_000 -> 1_500.0
            maxValue <= 15_000 -> 3_000.0
            maxValue <= 45_000 -> 15_000.0
            maxValue <= 1_50_000 -> 25_000.0
            else -> 50_000.0
        }
        return ceil(maxValue / step) * step
    }
}
