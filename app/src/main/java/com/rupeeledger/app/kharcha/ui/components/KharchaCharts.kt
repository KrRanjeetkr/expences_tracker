package com.rupeeledger.app.kharcha.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeeledger.app.kharcha.data.CategoryShare
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.data.MonthFlowPoint
import com.rupeeledger.app.kharcha.data.PaymentSplitItem
import com.rupeeledger.app.ui.theme.DisplayFont
import com.rupeeledger.app.ui.theme.KharchaColors
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * §8.6 Half-circle gauge (Budget used / Savings rate).
 */
@Composable
fun HalfCircleGauge(
    percent: Int,
    arcColor: Color,
    title: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    val clamped = percent.coerceIn(0, 100)
    KharchaCard(
        modifier = modifier,
        radius = 20.dp,
        paddingHorizontal = 14.dp,
        paddingVertical = 16.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(width = 138.dp, height = 78.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(modifier = Modifier.size(width = 138.dp, height = 78.dp)) {
                    val strokePx = 12.dp.toPx()
                    val diameter = minOf(size.width - strokePx, (size.height - strokePx / 2f) * 2f)
                    val left = (size.width - diameter) / 2f
                    val top = size.height - diameter / 2f - strokePx / 2f
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = KharchaColors.TrackLight,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(left, top),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    if (clamped > 0) {
                        drawArc(
                            color = arcColor,
                            startAngle = 180f,
                            sweepAngle = 180f * (clamped / 100f),
                            useCenter = false,
                            topLeft = Offset(left, top),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
                Text(
                    text = "$percent%",
                    fontFamily = DisplayFont,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = KharchaColors.Ink,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = KharchaColors.Ink
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = caption,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = KharchaColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * §8.1 Pulse (ECG) chart on dark #0F1522 panel with 14dp grid lines and pulsing ring on today.
 */
@Composable
fun PulseEcgChart(
    dailyTotals: List<Double>,
    dailyMax: Double,
    dailyMaxDay: Int,
    month: YearMonth,
    axisLabels: List<String>? = null,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "ecgPulse")
    val pulseT by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseT"
    )
    val monthShort = KharchaFormatters.formatMonthShort(month)
    val peakName = axisLabels?.getOrNull(dailyMaxDay - 1) ?: "$dailyMaxDay $monthShort"
    val maxLabel = "${KharchaFormatters.formatINR(dailyMax)} · $peakName"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(224.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(KharchaColors.EcgBg)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(224.dp)
        ) {
            val w = size.width
            val h = size.height
            val gridStep = 14.dp.toPx()

            // Grid lines
            var gx = gridStep
            while (gx < w) {
                drawLine(KharchaColors.EcgGrid, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                gx += gridStep
            }
            var gy = gridStep
            while (gy < h) {
                drawLine(KharchaColors.EcgGrid, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                gy += gridStep
            }

            if (dailyTotals.isEmpty()) return@Canvas
            val n = dailyTotals.size
            val step = w / n
            val base = h * (172f / 224f)
            val safeMax = dailyMax.takeIf { it > 0.0 } ?: 1.0
            val spikeScale = h * (140f / 224f)

            val path = Path().apply {
                moveTo(0f, base)
                dailyTotals.forEachIndexed { i, v ->
                    val cx = step * (i + 0.5f)
                    val spikeH = (v / safeMax).toFloat() * spikeScale
                    lineTo(cx - 5f, base)
                    lineTo(cx - 2.5f, base + 4f)
                    lineTo(cx, base - spikeH)
                    lineTo(cx + 2.5f, base + 8f)
                    lineTo(cx + 5f, base)
                }
                lineTo(w, base)
            }

            drawPath(
                path = path,
                color = KharchaColors.Accent,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Peak dot + label
            val maxIdx = (dailyMaxDay - 1).coerceIn(0, dailyTotals.lastIndex)
            val maxX = step * (maxIdx + 0.5f)
            val maxY = base - ((dailyTotals[maxIdx] / safeMax).toFloat() * spikeScale)
            drawCircle(KharchaColors.Accent, radius = 3.5.dp.toPx(), center = Offset(maxX, maxY))

            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = Color.White.toArgb()
                    textSize = 11.sp.toPx()
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    textAlign = if (maxX > w * 0.45f) {
                        android.graphics.Paint.Align.RIGHT
                    } else {
                        android.graphics.Paint.Align.LEFT
                    }
                }
                val labelX = if (maxX > w * 0.45f) maxX - 8.dp.toPx() else maxX + 8.dp.toPx()
                drawText(maxLabel, labelX, (maxY + 4.dp.toPx()).coerceAtLeast(18.dp.toPx()), paint)
            }

            // Today's pulsing ring
            val todayX = step * (dailyTotals.lastIndex + 0.5f)
            val todayY = base - ((dailyTotals.last() / safeMax).toFloat() * spikeScale)
            val ringRadius = (4f + pulseT * 7.5f).dp.toPx()
            drawCircle(
                color = KharchaColors.Accent.copy(alpha = (1f - pulseT) * 0.55f),
                radius = ringRadius,
                center = Offset(todayX, todayY)
            )
            drawCircle(KharchaColors.Accent, radius = 4.dp.toPx(), center = Offset(todayX, todayY))
            drawCircle(
                color = KharchaColors.Ink,
                radius = 4.dp.toPx(),
                center = Offset(todayX, todayY),
                style = Stroke(width = 2.dp.toPx())
            )

            // X labels
            drawContext.canvas.nativeCanvas.apply {
                val axisPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = KharchaColors.OnDarkMuted.toArgb()
                    textSize = 11.sp.toPx()
                }
                val yLabel = h - 10.dp.toPx()
                if (axisLabels != null && axisLabels.isNotEmpty()) {
                    axisPaint.textAlign = android.graphics.Paint.Align.LEFT
                    drawText(axisLabels.first(), 6.dp.toPx(), yLabel, axisPaint)
                    if (axisLabels.size >= 3) {
                        val midIdx = axisLabels.size / 2
                        axisPaint.textAlign = android.graphics.Paint.Align.CENTER
                        drawText(axisLabels[midIdx], step * (midIdx + 0.5f), yLabel, axisPaint)
                    }
                    axisPaint.textAlign = android.graphics.Paint.Align.RIGHT
                    drawText(axisLabels.last(), w - 6.dp.toPx(), yLabel, axisPaint)
                } else {
                    axisPaint.textAlign = android.graphics.Paint.Align.LEFT
                    drawText("1 $monthShort", 6.dp.toPx(), yLabel, axisPaint)
                    axisPaint.textAlign = android.graphics.Paint.Align.CENTER
                    if (n >= 8) drawText("8", step * 7.5f, yLabel, axisPaint)
                    if (n >= 15) drawText("15", step * 14.5f, yLabel, axisPaint)
                    axisPaint.textAlign = android.graphics.Paint.Align.RIGHT
                    drawText(n.toString(), w - 6.dp.toPx(), yLabel, axisPaint)
                }
            }
        }
    }
}

/**
 * §8.2 Daily Line and Area chart.
 *
 * Smooth curve with a soft green gradient underneath, a dashed "average" guide, an animated draw-in,
 * and tap / horizontal drag to read any day's exact amount. The peak gets a small pill label.
 */
@Composable
fun DailyLineOrAreaChart(
    dailyTotals: List<Double>,
    dailyMax: Double,
    dailyMaxDay: Int,
    @Suppress("UNUSED_PARAMETER") yAxisMax: Double,
    month: YearMonth,
    filledArea: Boolean,
    axisLabels: List<String>? = null,
    modifier: Modifier = Modifier
) {
    val monthShort = KharchaFormatters.formatMonthShort(month)
    val n = dailyTotals.size
    val yMax = niceAxisMax(dailyMax)
    val average = if (n > 0) dailyTotals.sum() / n else 0.0
    val hasData = dailyTotals.any { it > 0.0 }
    fun labelFor(idx: Int) = axisLabels?.getOrNull(idx) ?: "${idx + 1} $monthShort"

    val reveal = remember(dailyTotals) { Animatable(0f) }
    LaunchedEffect(dailyTotals) { reveal.animateTo(1f, tween(durationMillis = 750, easing = FastOutSlowInEasing)) }
    var selected by remember(dailyTotals) { mutableStateOf<Int?>(null) }

    val line = KharchaColors.Primary
    val fillTop = line.copy(alpha = if (filledArea) 0.34f else 0.16f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(224.dp)
            .chartTouch(n, leftPadDp = 40f, rightPadDp = 8f) { selected = it }
    ) {
        val g = ChartGeometry(this, leftPad = 40.dp.toPx(), rightPad = 8.dp.toPx(), topPad = 22.dp.toPx(), bottomPad = 28.dp.toPx())
        drawDayAxis(g, n, axisLabels, monthShort)

        if (n == 0 || !hasData) {
            drawEmptyState(g, "No spending yet")
            return@Canvas
        }
        drawYGrid(g, yMax)

        val pts = dailyTotals.mapIndexed { i, v -> g.point(i, n, v, yMax) }
        val curve = smoothPath(pts)

        clipRect(right = g.left + g.plotW * reveal.value + 2f) {
            drawPath(
                path = closedArea(curve, pts, g.bottom),
                brush = Brush.verticalGradient(listOf(fillTop, line.copy(alpha = 0f)), startY = g.top, endY = g.bottom)
            )
            drawPath(curve, color = line, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        // Dashed average guide
        if (average > 0) {
            val ay = g.yFor(average, yMax)
            drawLine(
                color = KharchaColors.TextMuted.copy(alpha = 0.45f),
                start = Offset(g.left, ay),
                end = Offset(g.right, ay),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
            )
            drawSmallLabel("avg ${KharchaFormatters.formatCompact(average)}", g.right, ay - 5.dp.toPx(), alignRight = true)
        }

        if (reveal.value < 1f) return@Canvas

        val sel = selected
        if (sel != null) {
            val p = pts[sel]
            drawGuide(g, p.x)
            drawDot(p, line, radius = 6.dp.toPx())
            drawTooltip(g, p, title = labelFor(sel), lines = listOf(KharchaFormatters.formatINR(dailyTotals[sel]) to KharchaColors.Ink))
        } else {
            // Peak pill + today ring when nothing is being inspected
            val peakIdx = (dailyMaxDay - 1).coerceIn(0, pts.lastIndex)
            drawDot(pts[peakIdx], line, radius = 5.dp.toPx())
            drawPill(g, pts[peakIdx], "${KharchaFormatters.formatCompact(dailyMax)} · ${labelFor(peakIdx)}")
            if (peakIdx != pts.lastIndex) {
                drawCircle(Color.White, radius = 4.5.dp.toPx(), center = pts.last())
                drawCircle(line, radius = 4.5.dp.toPx(), center = pts.last(), style = Stroke(2.dp.toPx()))
            }
        }
    }
}

/**
 * §8.3 Daily bars: rounded, softly tinted columns that grow in, with the chosen day in solid green
 * and its value shown in a pill underneath.
 */
@Composable
fun DailyBarChart(
    dailyTotals: List<Double>,
    dailyMax: Double,
    month: YearMonth,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    axisLabels: List<String>? = null,
    modifier: Modifier = Modifier
) {
    val safeMax = niceAxisMax(dailyMax)
    val monthShort = KharchaFormatters.formatMonthShort(month)
    val clampedSel = selectedDay.coerceIn(1, dailyTotals.size.coerceAtLeast(1))
    val selValue = dailyTotals.getOrElse(clampedSel - 1) { 0.0 }
    val selLabel = axisLabels?.getOrNull(clampedSel - 1) ?: "$clampedSel $monthShort"
    val grow = remember(dailyTotals) { Animatable(0f) }
    LaunchedEffect(dailyTotals) { grow.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing)) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(224.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (dailyTotals.size > 20) 3.dp else 6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            dailyTotals.forEachIndexed { idx, value ->
                val day = idx + 1
                val isSelected = day == clampedSel
                val ratio = (value / safeMax).toFloat().coerceIn(0f, 1f) * grow.value
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSelectDay(day) },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    // Faint full-height track so empty days still read as "a day".
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(KharchaColors.Primary.copy(alpha = if (isSelected) 0.08f else 0.035f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(ratio.coerceAtLeast(if (value > 0) 0.03f else 0f))
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (isSelected) {
                                    Brush.verticalGradient(listOf(KharchaColors.Primary, KharchaColors.Primary.copy(alpha = 0.78f)))
                                } else {
                                    Brush.verticalGradient(
                                        listOf(KharchaColors.Primary.copy(alpha = 0.38f), KharchaColors.Primary.copy(alpha = 0.22f))
                                    )
                                }
                            )
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val axisStyle = MaterialTheme.typography.labelMedium
            if (axisLabels != null && axisLabels.isNotEmpty()) {
                Text(axisLabels.first(), style = axisStyle)
                if (axisLabels.size >= 3) Text(axisLabels[axisLabels.size / 2], style = axisStyle)
                Text(axisLabels.last(), style = axisStyle)
            } else {
                Text("1 $monthShort", style = axisStyle)
                if (dailyTotals.size >= 8) Text("8", style = axisStyle)
                if (dailyTotals.size >= 15) Text("15", style = axisStyle)
                Text(dailyTotals.size.toString(), style = axisStyle)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(KharchaColors.Primary.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = selLabel, fontSize = 12.sp, color = KharchaColors.TextMuted)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = KharchaFormatters.formatINR(selValue),
                    fontFamily = DisplayFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KharchaColors.Primary
                )
            }
        }
    }
}

/**
 * §8.4 Donut & Pie chart by category with strict draw order & right-side legend.
 */
@Composable
fun CategoryDonutOrPieChart(
    shares: List<CategoryShare>,
    totalSpent: Double,
    isDonut: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(224.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(
            modifier = Modifier.size(148.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(148.dp)) {
                val radius = minOf(size.width, size.height) / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                if (shares.isEmpty() || totalSpent <= 0.0) {
                    drawCircle(color = KharchaColors.TrackLight, radius = radius, center = center)
                } else {
                    var startDeg = -90f
                    shares.forEach { item ->
                        val sweep = (item.pct / 100f) * 360f
                        drawArc(
                            color = item.category.chartColor,
                            startAngle = startDeg,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = Offset(0f, 0f),
                            size = Size(size.width, size.height)
                        )
                        drawArc(
                            color = Color.White,
                            startAngle = startDeg,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = Offset(0f, 0f),
                            size = Size(size.width, size.height),
                            style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                        )
                        if (!isDonut && item.pct >= 20) {
                            val midRad = ((startDeg + sweep / 2f) * PI / 180.0)
                            val labelR = radius * 0.62f
                            val lx = center.x + (labelR * cos(midRad)).toFloat()
                            val ly = center.y + (labelR * sin(midRad)).toFloat() + 4.dp.toPx()
                            drawContext.canvas.nativeCanvas.drawText(
                                "${item.pct}%",
                                lx,
                                ly,
                                android.graphics.Paint().apply {
                                    isAntiAlias = true
                                    color = Color.White.toArgb()
                                    textSize = 12.sp.toPx()
                                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                                    textAlign = android.graphics.Paint.Align.CENTER
                                }
                            )
                        }
                        startDeg += sweep
                    }
                }
                if (isDonut) {
                    drawCircle(color = Color.White, radius = 50.dp.toPx(), center = center)
                }
            }
            if (isDonut) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = KharchaFormatters.formatCompact(totalSpent),
                        fontFamily = DisplayFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = KharchaColors.Ink
                    )
                    Text(
                        text = "spent",
                        fontSize = 12.sp,
                        color = KharchaColors.TextMuted
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            shares.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(item.category.chartColor)
                    )
                    Text(
                        text = item.category.displayName,
                        fontSize = 14.sp,
                        color = KharchaColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${item.pct}%",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KharchaColors.Ink
                    )
                }
            }
        }
    }
}

/**
 * §8.5 Calendar heatmap (7 columns M T W T F S S, lime ramp).
 */
@Composable
fun CalendarHeatmapChart(
    month: YearMonth,
    today: LocalDate,
    dailyTotals: List<Double>,
    onDayClick: ((Int, Double) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val firstDayOfWeek = month.atDay(1).dayOfWeek.value // 1=Mon .. 7=Sun
    val leadingBlanks = firstDayOfWeek - 1
    val daysInMonth = month.lengthOfMonth()
    val totalCells = leadingBlanks + daysInMonth
    val rows = (totalCells + 6) / 7

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(224.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                Text(
                    text = d,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KharchaColors.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - leadingBlanks + 1
                        if (dayNum !in 1..daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f).height(28.dp))
                        } else {
                            val date = month.atDay(dayNum)
                            val isFuture = date.isAfter(today)
                            val isToday = date == today
                            val amount = dailyTotals.getOrElse(dayNum - 1) { 0.0 }
                            val (bg, fg) = when {
                                isFuture -> Color.White to KharchaColors.Placeholder
                                amount < 1_000 -> KharchaColors.Heat1 to KharchaColors.Ink
                                amount < 2_000 -> KharchaColors.Heat2 to KharchaColors.Ink
                                amount < 3_000 -> KharchaColors.Heat3 to KharchaColors.Ink
                                else -> KharchaColors.Heat4 to Color.White
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .then(
                                        when {
                                            isToday -> Modifier.border(2.dp, KharchaColors.Primary, RoundedCornerShape(8.dp))
                                            isFuture -> Modifier.border(1.dp, KharchaColors.Axis, RoundedCornerShape(8.dp))
                                            else -> Modifier
                                        }
                                    )
                                    .clickable(enabled = !isFuture && onDayClick != null) {
                                        onDayClick?.invoke(dayNum, amount)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = fg
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Less", fontSize = 12.sp, color = KharchaColors.TextMuted)
            Spacer(Modifier.width(6.dp))
            listOf(KharchaColors.Heat1, KharchaColors.Heat2, KharchaColors.Heat3, KharchaColors.Heat4).forEach { color ->
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text("More", fontSize = 12.sp, color = KharchaColors.TextMuted)
        }
    }
}

/**
 * §8.7 Income vs Expenses over the last months.
 *
 * Two smooth curves (income in green, expenses in warm orange) with soft gradients, an axis scaled to
 * the real amounts, and a tap-to-inspect month card showing in / out / net. The latest month is
 * selected by default so the card always answers "how did this month go?".
 */
@Composable
fun IncomeVsExpenseChart(
    points: List<MonthFlowPoint>,
    modifier: Modifier = Modifier
) {
    val n = points.size
    val yMax = niceAxisMax(points.maxOfOrNull { maxOf(it.income, it.expenses) } ?: 0.0)
    val hasData = points.any { it.income > 0 || it.expenses > 0 }
    val reveal = remember(points) { Animatable(0f) }
    LaunchedEffect(points) { reveal.animateTo(1f, tween(durationMillis = 800, easing = FastOutSlowInEasing)) }
    var selected by remember(points) { mutableStateOf<Int?>(if (n > 0) n - 1 else null) }

    val incomeColor = KharchaColors.Primary
    val expenseColor = KharchaColors.ExpenseLine

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .chartTouch(n, leftPadDp = 40f, rightPadDp = 14f) { idx -> if (idx != null) selected = idx }
    ) {
        val g = ChartGeometry(
            this,
            leftPad = 40.dp.toPx(),
            rightPad = 14.dp.toPx(),
            topPad = (if (hasData) 58 else 16).dp.toPx(),
            bottomPad = 26.dp.toPx()
        )
        if (hasData) drawYGrid(g, yMax)

        // Month labels
        drawContext.canvas.nativeCanvas.apply {
            val paint = axisPaint(this@Canvas)
            points.forEachIndexed { i, p ->
                paint.color = (if (i == selected) KharchaColors.Ink else KharchaColors.TextMuted).toArgb()
                paint.isFakeBoldText = i == selected
                drawText(p.label, g.xFor(i, n), size.height - 6.dp.toPx(), paint)
            }
        }

        if (n == 0 || !hasData) {
            drawEmptyState(g, "No income or expenses yet")
            return@Canvas
        }

        val inc = points.mapIndexed { i, p -> g.point(i, n, p.income, yMax) }
        val exp = points.mapIndexed { i, p -> g.point(i, n, p.expenses, yMax) }
        val incCurve = smoothPath(inc)
        val expCurve = smoothPath(exp)

        val sel = selected?.coerceIn(0, n - 1)
        if (sel != null) {
            // Soft column behind the inspected month
            val colW = if (n > 1) g.plotW / (n - 1) * 0.7f else 40.dp.toPx()
            drawRoundRect(
                color = KharchaColors.Primary.copy(alpha = 0.05f),
                topLeft = Offset(g.xFor(sel, n) - colW / 2, g.top - 4.dp.toPx()),
                size = Size(colW, g.bottom - g.top + 4.dp.toPx()),
                cornerRadius = CornerRadius(10.dp.toPx())
            )
        }

        clipRect(right = g.left + g.plotW * reveal.value + 8f) {
            drawPath(
                closedArea(incCurve, inc, g.bottom),
                brush = Brush.verticalGradient(listOf(incomeColor.copy(alpha = 0.22f), incomeColor.copy(alpha = 0f)), startY = g.top, endY = g.bottom)
            )
            drawPath(
                closedArea(expCurve, exp, g.bottom),
                brush = Brush.verticalGradient(listOf(expenseColor.copy(alpha = 0.16f), expenseColor.copy(alpha = 0f)), startY = g.top, endY = g.bottom)
            )
            drawPath(incCurve, incomeColor, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(expCurve, expenseColor, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        if (reveal.value < 1f || sel == null) return@Canvas

        drawDot(inc[sel], incomeColor, radius = 5.dp.toPx())
        drawDot(exp[sel], expenseColor, radius = 5.dp.toPx())

        // Summary card pinned to the top of the plot, above the selected month.
        val p = points[sel]
        val net = p.income - p.expenses
        drawTooltip(
            g,
            anchor = Offset(g.xFor(sel, n), g.top - 6.dp.toPx()),
            title = KharchaFormatters.formatMonthYear(p.yearMonth),
            lines = listOf(
                "In  ${KharchaFormatters.formatCompact(p.income)}" to incomeColor,
                "Out ${KharchaFormatters.formatCompact(p.expenses)}" to expenseColor,
                "${if (net >= 0) "Saved" else "Over"} ${KharchaFormatters.formatCompact(kotlin.math.abs(net))}" to
                    (if (net >= 0) KharchaColors.Income else KharchaColors.DangerText)
            ),
            pinTop = true
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Shared drawing helpers for the line charts above.
// ---------------------------------------------------------------------------------------------

/** Rounds a max value up to a friendly axis top: 1, 2, 2.5, 5 × 10^k (₹0 data still gets ₹1K). */
internal fun niceAxisMax(raw: Double): Double {
    if (raw <= 0.0) return 1_000.0
    val exp = kotlin.math.floor(kotlin.math.log10(raw))
    val base = Math.pow(10.0, exp)
    val f = raw / base
    val nice = when {
        f <= 1.0 -> 1.0
        f <= 2.0 -> 2.0
        f <= 2.5 -> 2.5
        f <= 5.0 -> 5.0
        else -> 10.0
    }
    // Leave ~8% headroom so the top point never kisses the frame.
    val top = nice * base
    return if (raw > top * 0.92) {
        when (nice) { 1.0 -> 2.0; 2.0 -> 2.5; 2.5 -> 5.0; 5.0 -> 10.0; else -> 20.0 } * base
    } else top
}

private class ChartGeometry(
    scope: DrawScope,
    val leftPad: Float,
    rightPad: Float,
    topPad: Float,
    bottomPad: Float
) {
    val left = leftPad
    val right = scope.size.width - rightPad
    val top = topPad
    val bottom = scope.size.height - bottomPad
    val plotW = right - left
    val plotH = bottom - top

    fun xFor(i: Int, n: Int) = if (n > 1) left + plotW * i / (n - 1) else left + plotW / 2f
    fun yFor(v: Double, yMax: Double) = bottom - (v / yMax).toFloat().coerceIn(0f, 1f) * plotH
    fun point(i: Int, n: Int, v: Double, yMax: Double) = Offset(xFor(i, n), yFor(v, yMax))
}

/** Tap or horizontal-drag to pick the nearest point. Vertical drags still scroll the page. */
@Composable
private fun Modifier.chartTouch(
    count: Int,
    leftPadDp: Float,
    rightPadDp: Float,
    onSelect: (Int?) -> Unit
): Modifier {
    // pointerInput only restarts when `count` changes, so it must always call the latest lambda:
    // after new data with the same number of points, a captured old lambda wrote to stale state.
    val latestOnSelect by rememberUpdatedState(onSelect)
    return chartTouchInternal(count, leftPadDp, rightPadDp) { latestOnSelect(it) }
}

private fun Modifier.chartTouchInternal(
    count: Int,
    leftPadDp: Float,
    rightPadDp: Float,
    onSelect: (Int?) -> Unit
): Modifier = this
    .pointerInput(count) {
        detectTapGestures { pos -> onSelect(nearestIndex(pos.x, count, leftPadDp.dp.toPx(), size.width - rightPadDp.dp.toPx())) }
    }
    .pointerInput(count) {
        detectHorizontalDragGestures(
            onDragStart = { pos -> onSelect(nearestIndex(pos.x, count, leftPadDp.dp.toPx(), size.width - rightPadDp.dp.toPx())) },
            onHorizontalDrag = { change, _ ->
                change.consume()
                onSelect(nearestIndex(change.position.x, count, leftPadDp.dp.toPx(), size.width - rightPadDp.dp.toPx()))
            }
        )
    }

private fun nearestIndex(x: Float, count: Int, left: Float, right: Float): Int? {
    if (count <= 0) return null
    if (count == 1) return 0
    val t = ((x - left) / (right - left)).coerceIn(0f, 1f)
    return kotlin.math.round(t * (count - 1)).toInt()
}

/** Smooth curve through the points; horizontal tangents mean it never dips below a ₹0 day. */
private fun smoothPath(pts: List<Offset>): Path = Path().apply {
    if (pts.isEmpty()) return@apply
    moveTo(pts[0].x, pts[0].y)
    for (i in 1 until pts.size) {
        val a = pts[i - 1]
        val b = pts[i]
        val midX = (a.x + b.x) / 2f
        cubicTo(midX, a.y, midX, b.y, b.x, b.y)
    }
}

private fun closedArea(curve: Path, pts: List<Offset>, bottom: Float): Path = Path().apply {
    addPath(curve)
    lineTo(pts.last().x, bottom)
    lineTo(pts.first().x, bottom)
    close()
}

private fun axisPaint(scope: DrawScope) = android.graphics.Paint().apply {
    isAntiAlias = true
    color = KharchaColors.TextMuted.toArgb()
    textSize = with(scope) { 11.sp.toPx() }
    textAlign = android.graphics.Paint.Align.CENTER
}

private fun DrawScope.drawYGrid(g: ChartGeometry, yMax: Double) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx()))
    listOf(1f, 0.5f).forEach { frac ->
        val y = g.top + g.plotH * (1f - frac)
        drawLine(KharchaColors.Axis.copy(alpha = 0.7f), Offset(g.left, y), Offset(g.right, y), 1.dp.toPx(), pathEffect = dash)
    }
    drawLine(KharchaColors.Border, Offset(g.left, g.bottom), Offset(g.right, g.bottom), 1.dp.toPx())
    drawContext.canvas.nativeCanvas.apply {
        val paint = axisPaint(this@drawYGrid).apply { textAlign = android.graphics.Paint.Align.RIGHT }
        listOf(1f, 0.5f, 0f).forEach { frac ->
            val y = g.top + g.plotH * (1f - frac) + 4.dp.toPx()
            val text = if (frac == 0f) "0" else KharchaFormatters.formatCompact(yMax * frac, includeSymbol = false)
            drawText(text, g.left - 8.dp.toPx(), y, paint)
        }
    }
}

private fun DrawScope.drawDayAxis(g: ChartGeometry, n: Int, axisLabels: List<String>?, monthShort: String) {
    if (n == 0) return
    drawContext.canvas.nativeCanvas.apply {
        val paint = axisPaint(this@drawDayAxis)
        val y = size.height - 6.dp.toPx()
        fun at(i: Int, text: String, align: android.graphics.Paint.Align) {
            paint.textAlign = align
            drawText(text, g.xFor(i, n), y, paint)
        }
        if (!axisLabels.isNullOrEmpty()) {
            at(0, axisLabels.first(), android.graphics.Paint.Align.LEFT)
            if (axisLabels.size >= 3) at(axisLabels.size / 2, axisLabels[axisLabels.size / 2], android.graphics.Paint.Align.CENTER)
            at(n - 1, axisLabels.last(), android.graphics.Paint.Align.RIGHT)
        } else {
            at(0, "1 $monthShort", android.graphics.Paint.Align.LEFT)
            if (n >= 15) at(14, "15", android.graphics.Paint.Align.CENTER)
            at(n - 1, n.toString(), android.graphics.Paint.Align.RIGHT)
        }
    }
}

/**
 * Empty chart: just the baseline, a faint dashed "sample" wave so the card still reads as a chart,
 * and the message in a soft pill so no line ever runs through the text.
 */
private fun DrawScope.drawEmptyState(g: ChartGeometry, text: String) {
    drawLine(KharchaColors.Border, Offset(g.left, g.bottom), Offset(g.right, g.bottom), 1.dp.toPx())
    val wave = Path().apply {
        val steps = 48
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = g.left + g.plotW * t
            val y = g.bottom - g.plotH * (0.30f + 0.16f * sin(t * 2.6f * PI.toFloat() + 0.6f).toFloat() + 0.10f * t)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
    }
    drawPath(
        wave,
        color = KharchaColors.Axis,
        style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 7.dp.toPx())))
    )
    val paint = axisPaint(this).apply {
        textSize = 13.sp.toPx()
        color = KharchaColors.TextMuted.toArgb()
    }
    val padH = 14.dp.toPx()
    val h = 32.dp.toPx()
    val w = paint.measureText(text) + padH * 2
    val cx = (g.left + g.right) / 2f
    val cy = g.top + g.plotH * 0.42f
    drawRoundRect(KharchaColors.Bg, Offset(cx - w / 2, cy - h / 2), Size(w, h), CornerRadius(h / 2))
    drawContext.canvas.nativeCanvas.drawText(text, cx, cy + 4.5.dp.toPx(), paint)
}

private fun DrawScope.drawSmallLabel(text: String, x: Float, y: Float, alignRight: Boolean) {
    drawContext.canvas.nativeCanvas.drawText(
        text, x, y,
        axisPaint(this).apply {
            textSize = 10.sp.toPx()
            textAlign = if (alignRight) android.graphics.Paint.Align.RIGHT else android.graphics.Paint.Align.LEFT
        }
    )
}

private fun DrawScope.drawGuide(g: ChartGeometry, x: Float) {
    drawLine(
        color = KharchaColors.Primary.copy(alpha = 0.35f),
        start = Offset(x, g.top),
        end = Offset(x, g.bottom),
        strokeWidth = 1.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
    )
}

/** Filled dot with a white ring and a faint halo. */
private fun DrawScope.drawDot(center: Offset, color: Color, radius: Float) {
    drawCircle(color.copy(alpha = 0.18f), radius = radius * 2f, center = center)
    drawCircle(Color.White, radius = radius + 1.5.dp.toPx(), center = center)
    drawCircle(color, radius = radius - 0.5.dp.toPx(), center = center)
}

/** Small green pill above a point, e.g. the day's peak. Kept inside the plot horizontally. */
private fun DrawScope.drawPill(g: ChartGeometry, anchor: Offset, text: String) {
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.WHITE
        textSize = 11.sp.toPx()
        isFakeBoldText = true
    }
    val padH = 8.dp.toPx()
    val h = 22.dp.toPx()
    val w = paint.measureText(text) + padH * 2
    val x = (anchor.x - w / 2).coerceIn(g.left, g.right - w)
    val y = (anchor.y - h - 10.dp.toPx()).coerceAtLeast(0f)
    drawRoundRect(KharchaColors.Primary, Offset(x, y), Size(w, h), CornerRadius(h / 2))
    drawContext.canvas.nativeCanvas.drawText(text, x + padH, y + h / 2 + 4.dp.toPx(), paint)
}

/**
 * White rounded card with a soft border: a bold title and coloured value lines. Placed above the
 * anchor (or pinned to the top when [pinTop]) and clamped so it never leaves the chart.
 */
private fun DrawScope.drawTooltip(
    g: ChartGeometry,
    anchor: Offset,
    title: String,
    lines: List<Pair<String, Color>>,
    pinTop: Boolean = false
) {
    val titlePaint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = KharchaColors.TextMuted.toArgb()
        textSize = 11.sp.toPx()
    }
    val valuePaint = android.graphics.Paint().apply {
        isAntiAlias = true
        textSize = 13.sp.toPx()
        isFakeBoldText = true
    }
    val pad = 10.dp.toPx()
    val gap = 8.dp.toPx()
    // Lines sit side by side when there are several (keeps the card short), stacked when single.
    val valuesW = lines.sumOf { valuePaint.measureText(it.first).toDouble() }.toFloat() + gap * (lines.size - 1)
    val w = maxOf(titlePaint.measureText(title), valuesW) + pad * 2
    val h = pad * 2 + 13.sp.toPx() + 15.sp.toPx()
    val x = (anchor.x - w / 2).coerceIn(0f, size.width - w)
    val y = if (pinTop) 0f else (anchor.y - h - 14.dp.toPx()).coerceAtLeast(0f)

    drawRoundRect(KharchaColors.Ink.copy(alpha = 0.06f), Offset(x, y + 2.dp.toPx()), Size(w, h), CornerRadius(12.dp.toPx()))
    drawRoundRect(Color.White, Offset(x, y), Size(w, h), CornerRadius(12.dp.toPx()))
    drawRoundRect(KharchaColors.Border, Offset(x, y), Size(w, h), CornerRadius(12.dp.toPx()), style = Stroke(1.dp.toPx()))

    drawContext.canvas.nativeCanvas.apply {
        drawText(title, x + pad, y + pad + 10.sp.toPx(), titlePaint)
        var cx = x + pad
        val vy = y + pad + 13.sp.toPx() + 14.sp.toPx()
        lines.forEach { (text, color) ->
            valuePaint.color = color.toArgb()
            drawText(text, cx, vy, valuePaint)
            cx += valuePaint.measureText(text) + gap
        }
    }
}

/**
 * §8.7 Budget Pace chart: cumulative spend lime area vs dashed even-pace line.
 */
@Composable
fun BudgetPaceChart(
    cumulativeSpend: List<Double>,
    monthlyBudget: Double,
    daysInMonth: Int,
    month: YearMonth,
    axisLabels: List<String>? = null,
    modifier: Modifier = Modifier
) {
    val monthShort = KharchaFormatters.formatMonthShort(month)
    val safeBudget = maxOf(monthlyBudget, cumulativeSpend.maxOrNull() ?: 1.0, 1.0)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(152.dp)
    ) {
        val leftPad = 8.dp.toPx()
        val rightPad = 8.dp.toPx()
        val topPad = 20.dp.toPx()
        val bottomY = size.height - 24.dp.toPx()
        val plotW = size.width - leftPad - rightPad
        val plotH = bottomY - topPad

        drawLine(KharchaColors.Axis, Offset(leftPad, bottomY), Offset(size.width - rightPad, bottomY), strokeWidth = 1.dp.toPx())

        // Even pace dashed line from 0 to monthlyBudget on last day
        val budgetEndY = bottomY - ((monthlyBudget / safeBudget).toFloat().coerceIn(0f, 1f) * plotH)
        drawLine(
            color = KharchaColors.TextMuted,
            start = Offset(leftPad, bottomY),
            end = Offset(size.width - rightPad, budgetEndY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        )

        if (cumulativeSpend.isNotEmpty()) {
            val denom = (daysInMonth - 1).coerceAtLeast(1)
            val pts = cumulativeSpend.mapIndexed { i, v ->
                val x = leftPad + (i.toFloat() / denom) * plotW
                val y = bottomY - ((v / safeBudget).toFloat().coerceIn(0f, 1f) * plotH)
                Offset(x, y)
            }
            val linePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
            }
            val areaPath = Path().apply {
                addPath(linePath)
                lineTo(pts.last().x, bottomY)
                lineTo(pts.first().x, bottomY)
                close()
            }
            drawPath(areaPath, color = KharchaColors.Accent.copy(alpha = 0.45f))
            drawPath(linePath, color = KharchaColors.Primary, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))

            val endPt = pts.last()
            drawCircle(KharchaColors.Primary, radius = 4.5.dp.toPx(), center = endPt)
            drawCircle(Color.White, radius = 4.5.dp.toPx(), center = endPt, style = Stroke(2.dp.toPx()))

            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = KharchaColors.Ink.toArgb()
                    textSize = 11.sp.toPx()
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                drawText(
                    KharchaFormatters.formatINR(cumulativeSpend.last()),
                    endPt.x.coerceIn(36.dp.toPx(), size.width - 36.dp.toPx()),
                    (endPt.y - 10.dp.toPx()).coerceAtLeast(12.dp.toPx()),
                    paint
                )

                val xPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = KharchaColors.TextMuted.toArgb()
                    textSize = 11.sp.toPx()
                }
                val labelY = size.height - 6.dp.toPx()
                val startLabel = axisLabels?.firstOrNull() ?: "1 $monthShort"
                val endLabel = axisLabels?.lastOrNull() ?: daysInMonth.toString()
                xPaint.textAlign = android.graphics.Paint.Align.LEFT
                drawText(startLabel, leftPad, labelY, xPaint)
                // Near the month's end "Today" and the last day's label would print on top of each
                // other ("Tod31ay"); then "Today" wins and the end label is dropped.
                val endLabelLeft = size.width - rightPad - xPaint.measureText(endLabel)
                var showEndLabel = true
                if (cumulativeSpend.size < daysInMonth) {
                    val half = xPaint.measureText("Today") / 2f
                    val todayX = endPt.x.coerceIn(leftPad + half, size.width - rightPad - half)
                    showEndLabel = todayX + half + 6.dp.toPx() < endLabelLeft
                    xPaint.textAlign = android.graphics.Paint.Align.CENTER
                    drawText("Today", todayX, labelY, xPaint)
                }
                if (showEndLabel) {
                    xPaint.textAlign = android.graphics.Paint.Align.RIGHT
                    drawText(endLabel, size.width - rightPad, labelY, xPaint)
                }
            }
        }
    }
}

/**
 * §5.5 #7 "How you paid" pie chart using payment method grey scale.
 */
@Composable
fun PaymentMethodPieChart(
    items: List<PaymentSplitItem>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Canvas(modifier = Modifier.size(124.dp)) {
            val radius = minOf(size.width, size.height) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            if (items.isEmpty()) {
                drawCircle(color = KharchaColors.TrackLight, radius = radius, center = center)
                return@Canvas
            }
            var startDeg = -90f
            items.forEach { item ->
                val sweep = (item.pct / 100f) * 360f
                drawArc(
                    color = item.method.chartColor,
                    startAngle = startDeg,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, size.height)
                )
                drawArc(
                    color = Color.White,
                    startAngle = startDeg,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, size.height),
                    style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                )
                if (item.pct >= 20) {
                    val midRad = ((startDeg + sweep / 2f) * PI / 180.0)
                    val lr = radius * 0.62f
                    val lx = center.x + (lr * cos(midRad)).toFloat()
                    val ly = center.y + (lr * sin(midRad)).toFloat() + 4.dp.toPx()
                    drawContext.canvas.nativeCanvas.drawText(
                        "${item.pct}%",
                        lx,
                        ly,
                        android.graphics.Paint().apply {
                            isAntiAlias = true
                            color = if (item.method.chartColor == KharchaColors.PayNetBanking) {
                                KharchaColors.Ink.toArgb()
                            } else {
                                Color.White.toArgb()
                            }
                            textSize = 11.sp.toPx()
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                            textAlign = android.graphics.Paint.Align.CENTER
                        }
                    )
                }
                startDeg += sweep
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(item.method.chartColor)
                    )
                    Text(
                        text = item.method.label,
                        fontSize = 14.sp,
                        color = KharchaColors.Ink,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = KharchaFormatters.formatINR(item.amount),
                        fontFamily = DisplayFont,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KharchaColors.Ink
                    )
                }
            }
        }
    }
}
