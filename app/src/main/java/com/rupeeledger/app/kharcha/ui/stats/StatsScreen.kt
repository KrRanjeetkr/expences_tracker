package com.rupeeledger.app.kharcha.ui.stats

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AreaChart
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.model.StatsChartType
import com.rupeeledger.app.kharcha.model.StatsPeriod
import com.rupeeledger.app.kharcha.ui.KharchaAppState
import com.rupeeledger.app.kharcha.ui.components.BudgetPaceChart
import com.rupeeledger.app.kharcha.ui.components.CalendarHeatmapChart
import com.rupeeledger.app.kharcha.ui.components.CategoryDonutOrPieChart
import com.rupeeledger.app.kharcha.ui.components.DailyBarChart
import com.rupeeledger.app.kharcha.ui.components.DailyLineOrAreaChart
import com.rupeeledger.app.kharcha.ui.components.HalfCircleGauge
import com.rupeeledger.app.kharcha.ui.components.IncomeVsExpenseChart
import com.rupeeledger.app.kharcha.ui.components.KharchaCard
import com.rupeeledger.app.kharcha.ui.components.KharchaProgressBar
import com.rupeeledger.app.kharcha.ui.components.KharchaSegmentedControl
import com.rupeeledger.app.kharcha.ui.components.PaymentMethodPieChart
import com.rupeeledger.app.kharcha.ui.components.PulseEcgChart
import com.rupeeledger.app.ui.theme.DisplayFont
import com.rupeeledger.app.ui.theme.KharchaColors
import java.time.YearMonth
import kotlin.math.abs

/**
 * Exact Statistics screen matching screenshots/05-statistics.png & design/Stats.dc.html.
 * Features the 7-chart switcher (Pulse, Line, Bar, Area, Donut, Pie, Days) plus
 * Income vs expenses, Budget pace, How you paid, Where it goes, and Insight card.
 */
@Composable
fun StatsScreen(
    state: KharchaAppState,
    onSelectMonth: (YearMonth) -> Unit,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onSelectChartType: (StatsChartType) -> Unit
) {
    val snap = state.statsSnapshot
    val period = snap.period
    val activeChartRaw = state.settings.statsChartType
    // Calendar heatmap only makes sense for a month grid; fall back to Line for Week/Year.
    val supportsCalendar = period == StatsPeriod.MONTH
    val activeChart = if (activeChartRaw == StatsChartType.CALENDAR && !supportsCalendar) {
        StatsChartType.LINE
    } else {
        activeChartRaw
    }
    val monthName = KharchaFormatters.formatFullMonth(snap.month)
    val monthShort = KharchaFormatters.formatMonthShort(snap.month)
    // Axis labels for the daily-style charts: null = month's day-numbered axis (unchanged).
    val axisLabels = if (period == StatsPeriod.MONTH) null else snap.bucketLabels
    val periodWord = when (period) {
        StatsPeriod.WEEK -> "this week"
        StatsPeriod.MONTH -> monthName
        StatsPeriod.YEAR -> snap.month.year.toString()
    }
    val spanLabel = when (period) {
        StatsPeriod.WEEK -> "last 7 days"
        StatsPeriod.MONTH -> "1\u2013${snap.lastDayShown} $monthShort"
        StatsPeriod.YEAR -> snap.month.year.toString()
    }
    val catSpanLabel = when (period) {
        StatsPeriod.WEEK -> "last 7 days"
        StatsPeriod.MONTH -> monthName
        StatsPeriod.YEAR -> snap.month.year.toString()
    }
    val seriesTitle = if (period == StatsPeriod.YEAR) "Monthly spending" else "Daily spending"
    var selectedBarDay by remember(snap.period, snap.month, snap.lastDayShown) {
        mutableIntStateOf(snap.dailyMaxDay.coerceIn(1, snap.dailyTotals.size.coerceAtLeast(1)))
    }
    var showMonthMenu by remember { mutableStateOf(false) }
    val availableMonths = remember(state.currentMonth) {
        (0..5).map { state.currentMonth.minusMonths(it.toLong()) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KharchaColors.Bg),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Statistics",
                    style = MaterialTheme.typography.headlineMedium,
                    color = KharchaColors.Ink
                )
                Box {
                    Surface(
                        modifier = Modifier.height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = KharchaColors.Surface,
                        border = BorderStroke(1.dp, KharchaColors.Border),
                        onClick = { showMonthMenu = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = KharchaColors.Ink,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = KharchaFormatters.formatMonthYear(state.selectedMonth),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = KharchaColors.Ink
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showMonthMenu,
                        onDismissRequest = { showMonthMenu = false },
                        containerColor = KharchaColors.Surface
                    ) {
                        availableMonths.forEach { ym ->
                            DropdownMenuItem(
                                text = { Text(KharchaFormatters.formatMonthYear(ym), color = KharchaColors.Ink) },
                                onClick = {
                                    showMonthMenu = false
                                    onSelectMonth(ym)
                                }
                            )
                        }
                    }
                }
            }
        }

        // 2. Period Segmented Control (Week | Month | Year)
        item {
            KharchaSegmentedControl(
                options = StatsPeriod.entries.map { it.label },
                selectedIndex = StatsPeriod.entries.indexOf(state.selectedPeriod),
                onSelect = { onSelectPeriod(StatsPeriod.entries[it]) }
            )
        }

        // 3. Two Half-Circle Gauges
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HalfCircleGauge(
                    percent = snap.budgetUsedPct,
                    arcColor = if (snap.isOverBudget) KharchaColors.DangerBar else KharchaColors.Primary,
                    title = "Budget used",
                    caption = "${KharchaFormatters.formatINR(snap.spent)} of ${KharchaFormatters.formatINR(snap.budget)}",
                    modifier = Modifier.weight(1f)
                )
                // A negative or huge raw rate (e.g. -19860% when income is ₹5) means nothing to a
                // reader, so the dial stays within 0-100% and the caption says what happened.
                val overspent = snap.saved < 0.0
                HalfCircleGauge(
                    percent = snap.savingsRate.coerceIn(0, 100),
                    arcColor = if (overspent) KharchaColors.DangerBar else KharchaColors.Info,
                    title = "Savings rate",
                    caption = when {
                        snap.income <= 0.0 -> "No income added yet"
                        overspent -> "${KharchaFormatters.formatINR(-snap.saved)} more than earned"
                        else -> "${KharchaFormatters.formatINR(snap.saved)} of ${KharchaFormatters.formatINR(snap.income)}"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Main Chart Card with 7-chart Switcher
        item {
            val (chartTitle, chartSub) = when (activeChart) {
                StatsChartType.PULSE -> "Spending pulse" to "Spend · $spanLabel"
                StatsChartType.LINE -> seriesTitle to "Line · $spanLabel"
                StatsChartType.BAR -> seriesTitle to "Bars · tap a ${if (period == StatsPeriod.YEAR) "month" else "day"}"
                StatsChartType.AREA -> seriesTitle to "Area · $spanLabel"
                StatsChartType.DONUT -> "By category" to "Donut · $catSpanLabel"
                StatsChartType.PIE -> "By category" to "Pie · $catSpanLabel"
                StatsChartType.CALENDAR -> "Spending calendar" to "Darker days cost more"
            }

            KharchaCard(
                modifier = Modifier.fillMaxWidth(),
                radius = 22.dp,
                paddingHorizontal = 20.dp,
                paddingVertical = 20.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = chartTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KharchaColors.Ink
                        )
                        Text(
                            text = chartSub,
                            fontSize = 13.sp,
                            color = KharchaColors.TextMuted
                        )
                    }
                    Text(
                        text = KharchaFormatters.formatINR(snap.spent),
                        fontFamily = DisplayFont,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = KharchaColors.Ink
                    )
                }

                Spacer(Modifier.height(14.dp))

                // 7-column chart type switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(KharchaColors.SegmentTrack)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StatsChartType.entries
                        .filter { it != StatsChartType.CALENDAR || supportsCalendar }
                        .forEach { chartType ->
                        val selected = activeChart == chartType
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) KharchaColors.Primary else Color.Transparent)
                                .clickable { onSelectChartType(chartType) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = chartTypeIcon(chartType),
                                contentDescription = chartType.label,
                                tint = if (selected) Color.White else KharchaColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = chartType.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else KharchaColors.TextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Crossfade(
                    targetState = activeChart,
                    animationSpec = tween(150),
                    label = "chartSwitch"
                ) { chartType ->
                    when (chartType) {
                        StatsChartType.PULSE -> PulseEcgChart(
                            dailyTotals = snap.dailyTotals,
                            dailyMax = snap.dailyMax,
                            dailyMaxDay = snap.dailyMaxDay,
                            month = snap.month,
                            axisLabels = axisLabels
                        )
                        StatsChartType.LINE -> DailyLineOrAreaChart(
                            dailyTotals = snap.dailyTotals,
                            dailyMax = snap.dailyMax,
                            dailyMaxDay = snap.dailyMaxDay,
                            yAxisMax = snap.yAxisMax,
                            month = snap.month,
                            filledArea = false,
                            axisLabels = axisLabels
                        )
                        StatsChartType.AREA -> DailyLineOrAreaChart(
                            dailyTotals = snap.dailyTotals,
                            dailyMax = snap.dailyMax,
                            dailyMaxDay = snap.dailyMaxDay,
                            yAxisMax = snap.yAxisMax,
                            month = snap.month,
                            filledArea = true,
                            axisLabels = axisLabels
                        )
                        StatsChartType.BAR -> DailyBarChart(
                            dailyTotals = snap.dailyTotals,
                            dailyMax = snap.dailyMax,
                            month = snap.month,
                            selectedDay = selectedBarDay,
                            onSelectDay = { selectedBarDay = it },
                            axisLabels = axisLabels
                        )
                        StatsChartType.DONUT -> CategoryDonutOrPieChart(
                            shares = snap.categoryShares,
                            totalSpent = snap.spent,
                            isDonut = true
                        )
                        StatsChartType.PIE -> CategoryDonutOrPieChart(
                            shares = snap.categoryShares,
                            totalSpent = snap.spent,
                            isDonut = false
                        )
                        StatsChartType.CALENDAR -> CalendarHeatmapChart(
                            month = snap.month,
                            today = snap.today,
                            dailyTotals = snap.dailyTotals,
                            onDayClick = { day, _ ->
                                selectedBarDay = day
                                onSelectChartType(StatsChartType.BAR)
                            }
                        )
                    }
                }
            }
        }

        // 5. Income vs expenses (6 months)
        item {
            val rangeLabel = if (snap.sixMonthHistory.size >= 2) {
                "${snap.sixMonthHistory.first().label}\u2013${snap.sixMonthHistory.last().label}"
            } else {
                monthShort
            }
            KharchaCard(modifier = Modifier.fillMaxWidth(), radius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Income vs expenses",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KharchaColors.Ink
                    )
                    Text(text = rangeLabel, fontSize = 13.sp, color = KharchaColors.TextMuted)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    LineLegend(KharchaColors.Primary, "Income", KharchaFormatters.formatINR(snap.income))
                    LineLegend(KharchaColors.ExpenseLine, "Expenses", KharchaFormatters.formatINR(snap.spent))
                }
                Spacer(Modifier.height(12.dp))
                IncomeVsExpenseChart(points = snap.sixMonthHistory)
            }
        }

        // 6. Budget pace
        item {
            val paceText = if (snap.paceDiff >= 0) {
                "${KharchaFormatters.formatINR(snap.paceDiff.toDouble())} under an even pace for $periodWord"
            } else {
                "${KharchaFormatters.formatINR(abs(snap.paceDiff).toDouble())} over an even pace for $periodWord"
            }
            KharchaCard(modifier = Modifier.fillMaxWidth(), radius = 22.dp) {
                Text(
                    text = "Budget pace",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KharchaColors.Ink
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = paceText,
                    fontSize = 13.sp,
                    color = if (snap.paceDiff >= 0) KharchaColors.TextMuted else KharchaColors.DangerText
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.width(14.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(KharchaColors.Primary))
                        Text("Spent so far", fontSize = 12.sp, color = KharchaColors.TextMuted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("----", fontSize = 12.sp, color = KharchaColors.TextMuted, fontWeight = FontWeight.Bold)
                        Text("Even pace to ${KharchaFormatters.formatINR(snap.budget)}", fontSize = 12.sp, color = KharchaColors.TextMuted)
                    }
                }
                Spacer(Modifier.height(10.dp))
                BudgetPaceChart(
                    cumulativeSpend = snap.cumulativeSpend,
                    monthlyBudget = snap.budget,
                    daysInMonth = snap.daysInMonth,
                    month = snap.month,
                    axisLabels = axisLabels
                )
            }
        }

        // 7. How you paid
        item {
            KharchaCard(modifier = Modifier.fillMaxWidth(), radius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "How you paid",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KharchaColors.Ink
                    )
                    Text(
                        text = if (snap.paymentCount == 1) "1 payment" else "${snap.paymentCount} payments",
                        fontSize = 13.sp,
                        color = KharchaColors.TextMuted
                    )
                }
                Spacer(Modifier.height(14.dp))
                PaymentMethodPieChart(items = snap.paymentSplit)
            }
        }

        // 8. Where it goes (Top 5)
        item {
            KharchaCard(modifier = Modifier.fillMaxWidth(), radius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Where it goes",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KharchaColors.Ink
                    )
                    Text("Top 5", fontSize = 13.sp, color = KharchaColors.TextMuted)
                }
                Spacer(Modifier.height(14.dp))
                if (snap.topSpends.isEmpty()) {
                    Text("No expenses recorded yet.", fontSize = 13.sp, color = KharchaColors.TextMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        snap.topSpends.forEach { item ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.title,
                                        fontSize = 14.sp,
                                        color = KharchaColors.Ink,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = KharchaFormatters.formatINR(item.amount),
                                        fontFamily = DisplayFont,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KharchaColors.Ink
                                    )
                                }
                                KharchaProgressBar(
                                    progress = item.ratio,
                                    fillColor = KharchaColors.Primary,
                                    trackColor = KharchaColors.Divider,
                                    height = 8.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 9. Dark Insight Card
        item {
            val diff = snap.vsLastMonth
            val isLess = (diff ?: 0.0) >= 0.0
            val highlightText = diff?.let {
                val word = if (isLess) "less" else "more"
                "${KharchaFormatters.formatINR(abs(it))} $word"
            }
            val biggestName = snap.biggestCategory?.displayName

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = KharchaColors.Primary
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KharchaColors.DarkRaised),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLess) Icons.Rounded.TrendingDown else Icons.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = KharchaColors.Accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = buildAnnotatedString {
                            if (highlightText != null) {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                    append(highlightText)
                                }
                                append(" than this time in ${snap.lastMonthName}.")
                                if (biggestName != null) {
                                    append(" $biggestName is still your biggest spend.")
                                }
                            } else if (biggestName != null) {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                    append(biggestName)
                                }
                                append(" is your biggest spend in $periodWord.")
                            } else {
                                append("Add a few expenses to unlock spending insights.")
                            }
                        },
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = KharchaColors.OnDarkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun LineLegend(color: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.width(8.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
        Text(text = label, fontSize = 13.sp, color = KharchaColors.TextMuted)
        Text(
            text = value,
            fontFamily = DisplayFont,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = KharchaColors.Ink
        )
    }
}

private fun chartTypeIcon(type: StatsChartType): ImageVector = when (type) {
    StatsChartType.PULSE -> Icons.Rounded.Waves
    StatsChartType.LINE -> Icons.Rounded.ShowChart
    StatsChartType.BAR -> Icons.Rounded.BarChart
    StatsChartType.AREA -> Icons.Rounded.AreaChart
    StatsChartType.DONUT -> Icons.Rounded.DonutLarge
    StatsChartType.PIE -> Icons.Rounded.PieChart
    StatsChartType.CALENDAR -> Icons.Rounded.GridOn
}
