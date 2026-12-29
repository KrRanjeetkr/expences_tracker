package com.rupeeledger.app.kharcha.ui.budgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeeledger.app.kharcha.data.BudgetCardStats
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.model.KharchaBudget
import com.rupeeledger.app.kharcha.model.KharchaCategory
import com.rupeeledger.app.kharcha.ui.KharchaAppState
import com.rupeeledger.app.kharcha.ui.components.CategoryIconTile
import com.rupeeledger.app.kharcha.ui.components.KharchaCard
import com.rupeeledger.app.kharcha.ui.components.KharchaEmptyState
import com.rupeeledger.app.kharcha.ui.components.KharchaProgressBar
import com.rupeeledger.app.kharcha.ui.components.KharchaSectionHeader
import com.rupeeledger.app.ui.theme.DisplayFont
import com.rupeeledger.app.ui.theme.KharchaColors
import java.util.UUID
import kotlin.math.abs

/**
 * Exact Budgets screen matching screenshots/06-budgets.png & design/Budgets.dc.html.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetsScreen(
    state: KharchaAppState,
    onSaveBudget: (KharchaBudget) -> Unit,
    onDeleteBudget: (String) -> Unit
) {
    val snap = state.homeSnapshot
    val monthName = KharchaFormatters.formatFullMonth(snap.month)
    val monthStr = snap.month.toString()

    var showEditor by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<KharchaBudget?>(null) }
    // Deleting is permanent (no Undo), so the trash icon asks first.
    var pendingDeleteBudget by remember { mutableStateOf<KharchaBudget?>(null) }

    if (showEditor) {
        var selCat by remember(editingBudget) {
            mutableStateOf(editingBudget?.category ?: KharchaCategory.FOOD)
        }
        var limitText by remember(editingBudget) {
            mutableStateOf(editingBudget?.limit?.toLong()?.toString().orEmpty())
        }

        AlertDialog(
            onDismissRequest = {
                showEditor = false
                editingBudget = null
            },
            containerColor = KharchaColors.Surface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingBudget == null) "New budget" else "Edit budget",
                        fontWeight = FontWeight.Bold,
                        color = KharchaColors.Ink
                    )
                    if (editingBudget != null) {
                        IconButton(
                            onClick = { pendingDeleteBudget = editingBudget }
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete budget",
                                tint = KharchaColors.DangerText
                            )
                        }
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Category", fontSize = 13.sp, color = KharchaColors.TextMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        KharchaCategory.expenseCategories.forEach { cat ->
                            val sel = selCat == cat
                            FilterChip(
                                selected = sel,
                                onClick = { selCat = cat },
                                label = { Text(cat.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = cat.tint,
                                    selectedLabelColor = cat.ink,
                                    containerColor = KharchaColors.Bg,
                                    labelColor = KharchaColors.Ink
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) limitText = it },
                        label = { Text("Monthly limit (₹)") },
                        placeholder = { Text("e.g., 15000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val limit = limitText.toDoubleOrNull() ?: 0.0
                        if (limit > 0.0) {
                            val existingId = editingBudget?.id
                                ?: state.budgets.firstOrNull { it.categoryId == selCat.id && it.month == monthStr }?.id
                                ?: "b_${selCat.id}_${UUID.randomUUID().toString().take(6)}"
                            onSaveBudget(
                                KharchaBudget(
                                    id = existingId,
                                    categoryId = selCat.id,
                                    month = monthStr,
                                    limit = limit
                                )
                            )
                        }
                        showEditor = false
                        editingBudget = null
                    }
                ) { Text("Save", color = KharchaColors.Ink, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showEditor = false
                        editingBudget = null
                    }
                ) { Text("Cancel", color = KharchaColors.TextMuted) }
            }
        )
    }

    pendingDeleteBudget?.let { budget ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBudget = null },
            containerColor = KharchaColors.Surface,
            title = {
                Text(
                    "Delete ${budget.category.displayName} budget?",
                    fontWeight = FontWeight.Bold,
                    color = KharchaColors.Ink
                )
            },
            text = {
                Text(
                    "The ${KharchaFormatters.formatINR(budget.limit)} limit for " +
                        "${KharchaFormatters.formatFullMonth(snap.month)} will be removed. " +
                        "Your expenses stay as they are.",
                    color = KharchaColors.TextMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBudget(budget.id)
                        pendingDeleteBudget = null
                        showEditor = false
                        editingBudget = null
                    }
                ) { Text("Delete", color = KharchaColors.DangerText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBudget = null }) {
                    Text("Keep", color = KharchaColors.Ink)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KharchaColors.Bg),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Budgets",
                    style = MaterialTheme.typography.headlineMedium,
                    color = KharchaColors.Ink
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KharchaColors.Primary,
                    onClick = {
                        editingBudget = null
                        showEditor = true
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            tint = KharchaColors.Accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "New budget",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Dark Hero Budget Card
        item {
            val isOver = snap.isOverBudget
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = KharchaColors.Primary
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "$monthName budget",
                        fontSize = 14.sp,
                        color = KharchaColors.OnDarkMuted
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = KharchaFormatters.formatINR(abs(snap.left)),
                            fontFamily = DisplayFont,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.7).sp,
                            color = if (isOver) KharchaColors.DangerBorder else Color.White
                        )
                        Text(
                            text = if (isOver) {
                                "over ${KharchaFormatters.formatINR(snap.budget)}"
                            } else {
                                "left of ${KharchaFormatters.formatINR(snap.budget)}"
                            },
                            fontSize = 14.sp,
                            color = KharchaColors.OnDarkMuted,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    KharchaProgressBar(
                        progress = if (snap.budget > 0) (snap.spent / snap.budget).toFloat() else 0f,
                        fillColor = if (isOver) KharchaColors.DangerBar else KharchaColors.Accent,
                        trackColor = KharchaColors.DarkTrack,
                        height = 10.dp
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = KharchaFormatters.formatINR(snap.safePerDay),
                                fontFamily = DisplayFont,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = " a day is safe",
                                fontSize = 14.sp,
                                color = KharchaColors.OnDarkMuted
                            )
                        }
                        Text(
                            text = "${snap.daysLeft} days left",
                            fontSize = 14.sp,
                            color = KharchaColors.OnDarkMuted
                        )
                    }
                }
            }
        }

        // Section Header
        item {
            Spacer(Modifier.height(4.dp))
            KharchaSectionHeader(
                title = "By category",
                metaText = state.budgetCards.size.let { n -> if (n == 1) "1 budget" else "$n budgets" }
            )
        }

        if (state.budgetCards.isEmpty()) {
            item {
                KharchaEmptyState(
                    icon = Icons.Rounded.TrackChanges,
                    title = "No category budgets yet",
                    subtitle = "Tap + New budget to set monthly limits per category.",
                    actionLabel = "New budget",
                    onAction = {
                        editingBudget = null
                        showEditor = true
                    }
                )
            }
        } else {
            items(state.budgetCards, key = { it.budget.id }) { card ->
                BudgetCategoryCard(
                    card = card,
                    onClick = {
                        editingBudget = card.budget
                        showEditor = true
                    }
                )
            }
        }
    }
}

@Composable
private fun BudgetCategoryCard(
    card: BudgetCardStats,
    onClick: () -> Unit
) {
    val cat = card.budget.category
    KharchaCard(
        modifier = Modifier.fillMaxWidth(),
        radius = 20.dp,
        paddingHorizontal = 14.dp,
        paddingVertical = 14.dp,
        border = if (card.isOver) BorderStroke(1.dp, KharchaColors.DangerBorder) else null,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconTile(category = cat, size = 38.dp, radius = 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cat.displayName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KharchaColors.Ink
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${KharchaFormatters.formatINR(card.spent)} of ${KharchaFormatters.formatINR(card.budget.limit)}",
                    fontSize = 13.sp,
                    color = KharchaColors.TextMuted
                )
            }
            Text(
                text = if (card.isOver) {
                    "Over by ${KharchaFormatters.formatINR(card.overBy)}"
                } else {
                    "${card.usedPct}%"
                },
                fontFamily = DisplayFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (card.isOver) KharchaColors.DangerText else KharchaColors.Ink
            )
        }
        Spacer(Modifier.height(12.dp))
        KharchaProgressBar(
            progress = if (card.isOver) 1f else card.usedPct / 100f,
            fillColor = if (card.isOver) KharchaColors.DangerBar else cat.chartColor,
            trackColor = KharchaColors.TrackLight,
            height = 6.dp
        )
    }
}
