package com.rupeeledger.app.kharcha.ui.home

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeeledger.app.BuildConfig
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.ui.KharchaAppState
import com.rupeeledger.app.kharcha.ui.components.KharchaCard
import com.rupeeledger.app.kharcha.ui.components.KharchaEmptyState
import com.rupeeledger.app.kharcha.ui.components.KharchaIconTile
import com.rupeeledger.app.kharcha.ui.components.KharchaProgressBar
import com.rupeeledger.app.kharcha.ui.components.KharchaSectionHeader
import com.rupeeledger.app.kharcha.ui.components.KharchaTransactionRow
import com.rupeeledger.app.ui.theme.DisplayFont
import com.rupeeledger.app.ui.theme.KharchaColors
import java.time.LocalTime
import kotlin.math.abs

/**
 * Exact Home screen matching screenshots/02-home.png & design/Home.dc.html.
 */
@Composable
fun HomeScreen(
    state: KharchaAppState,
    onOpenProfile: () -> Unit,
    onSeeAllTransactions: () -> Unit,
    onEditTransaction: (KharchaTransaction) -> Unit,
    onAddExpense: () -> Unit,
    onSmsActionClick: () -> Unit,
    onClearNotifications: () -> Unit
) {
    val snap = state.homeSnapshot
    val settings = state.settings
    val monthName = KharchaFormatters.formatFullMonth(snap.month)
    val recentFour = state.transactions.take(4)
    var showNotifications by remember { mutableStateOf(false) }

    val greeting = remember(state.zoneId) {
        KharchaFormatters.greetingForTime(LocalTime.now(state.zoneId))
    }

    if (showNotifications) {
        val overBudgets = state.budgetCards.filter { it.isOver }
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            containerColor = KharchaColors.Surface,
            title = { Text("Budget alerts", fontWeight = FontWeight.Bold, color = KharchaColors.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (overBudgets.isEmpty()) {
                        Text(
                            "You're on track across every category budget this month.",
                            color = KharchaColors.TextMuted
                        )
                    } else {
                        overBudgets.forEach { card ->
                            Text(
                                "${card.budget.category.displayName} is over budget by ${KharchaFormatters.formatINR(card.overBy)}.",
                                color = KharchaColors.DangerText,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Text(
                        "Daily summary is ${if (settings.dailyReminder) "on at ${settings.reminderTime}" else "off"}.",
                        color = KharchaColors.TextMuted,
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotifications = false }) {
                    Text("Done", color = KharchaColors.Ink, fontWeight = FontWeight.SemiBold)
                }
            }
        )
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(KharchaColors.Primary)
                        .clickable(onClick = onOpenProfile),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = settings.initials,
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = KharchaColors.Accent
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenProfile)
                ) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodySmall,
                        color = KharchaColors.TextMuted
                    )
                    Text(
                        text = settings.firstName,
                        style = MaterialTheme.typography.titleLarge,
                        color = KharchaColors.Ink
                    )
                }
                if (BuildConfig.ENABLE_SMS_SYNC) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = KharchaColors.Surface,
                        border = BorderStroke(1.dp, KharchaColors.Border),
                        enabled = !state.isSmsSyncing,
                        onClick = onSmsActionClick
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.isSmsSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = KharchaColors.Ink,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = "Sync bank SMS",
                                    tint = KharchaColors.Ink,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = KharchaColors.Surface,
                    border = BorderStroke(1.dp, KharchaColors.Border),
                    onClick = {
                        onClearNotifications()
                        showNotifications = true
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = "Alerts",
                            tint = KharchaColors.Ink,
                            modifier = Modifier.size(22.dp)
                        )
                        if (settings.hasUnreadNotification || state.budgetCards.any { it.isOver }) {
                            Box(
                                modifier = Modifier
                                    .offset(x = 7.dp, y = (-7).dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(KharchaColors.DangerBar)
                            )
                        }
                    }
                }
            }
        }

        // 2. Dark Hero Spend Card
        item {
            val isOver = snap.isOverBudget
            val pillBg = if (isOver) KharchaColors.DangerBar.copy(alpha = 0.2f) else KharchaColors.DarkRaised
            val pillFg = if (isOver) KharchaColors.DangerBorder else KharchaColors.Accent
            val barFill = if (isOver) KharchaColors.DangerBar else KharchaColors.Accent

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = KharchaColors.Primary
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Spent in $monthName",
                            fontSize = 14.sp,
                            color = KharchaColors.OnDarkMuted
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(pillBg)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (snap.budget > 0.0) "${snap.budgetUsedPct}% of budget" else "No income yet",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = pillFg
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = KharchaFormatters.formatINR(snap.spent),
                            fontFamily = DisplayFont,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp,
                            color = Color.White
                        )
                        if (snap.budget > 0.0) {
                            Text(
                                text = "/ ${KharchaFormatters.formatINR(snap.budget)}",
                                fontSize = 16.sp,
                                color = KharchaColors.OnDarkMuted,
                                modifier = Modifier.padding(bottom = 7.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    KharchaProgressBar(
                        progress = if (snap.budget > 0) (snap.spent / snap.budget).toFloat() else 0f,
                        fillColor = barFill,
                        trackColor = KharchaColors.DarkTrack,
                        height = 10.dp
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when {
                                snap.budget <= 0.0 -> "Add income to set a limit"
                                isOver -> "${KharchaFormatters.formatINR(abs(snap.left))} over"
                                else -> "${KharchaFormatters.formatINR(snap.left)} left"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                snap.budget <= 0.0 -> KharchaColors.OnDarkMuted
                                isOver -> KharchaColors.DangerBorder
                                else -> Color.White
                            }
                        )
                        Text(
                            text = "${snap.daysLeft} days to go",
                            fontSize = 14.sp,
                            color = KharchaColors.OnDarkMuted
                        )
                    }
                }
            }
        }

        // 3. Income & Saved Stat Tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    title = "Income",
                    amount = KharchaFormatters.formatINR(snap.income),
                    icon = Icons.Rounded.SouthWest,
                    iconTint = KharchaColors.Income,
                    iconBg = KharchaColors.IncomeSoft,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    title = "Saved",
                    amount = KharchaFormatters.formatINR(snap.saved),
                    icon = Icons.Rounded.AccountBalanceWallet,
                    iconTint = KharchaColors.TransportInk,
                    iconBg = KharchaColors.TransportTint,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Recent Transactions
        item {
            Spacer(Modifier.height(4.dp))
            KharchaSectionHeader(
                title = "Recent transactions",
                actionText = "See all",
                onActionClick = onSeeAllTransactions
            )
        }

        item {
            if (recentFour.isEmpty()) {
                KharchaEmptyState(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No transactions yet",
                    subtitle = "Tap + below to log your first expense or income.",
                    actionLabel = "Add expense",
                    onAction = onAddExpense
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KharchaColors.Surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        recentFour.forEachIndexed { idx, tx ->
                            val dateMeta = KharchaFormatters.formatHomeMetaDate(
                                tx.timestampMillis,
                                state.today,
                                state.zoneId
                            )
                            KharchaTransactionRow(
                                transaction = tx,
                                metaText = "${tx.category.displayName} · $dateMeta",
                                onClick = { onEditTransaction(tx) }
                            )
                            if (idx < recentFour.lastIndex) {
                                HorizontalDivider(
                                    color = KharchaColors.Divider,
                                    thickness = 1.dp,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    amount: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    iconBg: Color,
    modifier: Modifier = Modifier
) {
    KharchaCard(
        modifier = modifier,
        radius = 18.dp,
        paddingHorizontal = 16.dp,
        paddingVertical = 14.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KharchaIconTile(
                icon = icon,
                tint = iconTint,
                backgroundColor = iconBg,
                size = 28.dp,
                iconSize = 15.dp,
                radius = 9.dp
            )
            Text(
                text = title,
                fontSize = 13.sp,
                color = KharchaColors.TextMuted
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = amount,
            fontFamily = DisplayFont,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = KharchaColors.Ink,
            maxLines = 1
        )
    }
}
