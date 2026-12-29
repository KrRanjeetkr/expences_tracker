package com.rupeeledger.app.kharcha.ui.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.model.KharchaCategory
import com.rupeeledger.app.kharcha.model.KharchaPaymentMethod
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.TxType
import com.rupeeledger.app.kharcha.ui.KharchaAppState
import com.rupeeledger.app.kharcha.ui.components.KharchaCard
import com.rupeeledger.app.kharcha.ui.components.KharchaEmptyState
import com.rupeeledger.app.kharcha.ui.components.KharchaPrimaryButton
import com.rupeeledger.app.kharcha.ui.components.KharchaTransactionRow
import com.rupeeledger.app.domain.usecase.AmountSearch
import com.rupeeledger.app.ui.theme.DisplayFont
import com.rupeeledger.app.ui.theme.KharchaColors
import java.time.YearMonth

private enum class TypeFilter(val label: String) {
    ALL("All"),
    EXPENSES("Expenses"),
    INCOME("Income")
}

/**
 * Exact Transactions screen matching screenshots/04-transactions.png & design/Transactions.dc.html.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionsScreen(
    state: KharchaAppState,
    onSelectMonth: (YearMonth) -> Unit,
    onEditTransaction: (KharchaTransaction) -> Unit,
    onDeleteWithUndo: (KharchaTransaction) -> Unit,
    onAddExpense: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf(TypeFilter.ALL) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedCategories by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedMethods by remember { mutableStateOf<Set<KharchaPaymentMethod>>(emptySet()) }

    val availableMonths = remember(state.currentMonth, state.transactions) {
        (0..5).map { state.currentMonth.minusMonths(it.toLong()) }
    }

    val filteredMonthTxns = remember(
        state.transactions,
        state.selectedMonth,
        searchQuery,
        typeFilter,
        selectedCategories,
        selectedMethods
    ) {
        val q = searchQuery.trim().lowercase()
        state.transactions.filter { tx ->
            val txMonth = YearMonth.from(KharchaFormatters.toLocalDate(tx.timestampMillis, state.zoneId))
            if (txMonth != state.selectedMonth) return@filter false
            when (typeFilter) {
                TypeFilter.EXPENSES -> if (tx.type != TxType.EXPENSE) return@filter false
                TypeFilter.INCOME -> if (tx.type != TxType.INCOME) return@filter false
                TypeFilter.ALL -> Unit
            }
            if (selectedCategories.isNotEmpty() && tx.categoryId !in selectedCategories) return@filter false
            if (selectedMethods.isNotEmpty() && tx.paymentMethod !in selectedMethods) return@filter false
            if (q.isNotEmpty()) {
                val matchTitle = tx.title.lowercase().contains(q)
                val matchNote = tx.note.lowercase().contains(q)
                val matchCat = tx.category.displayName.lowercase().contains(q)
                val matchAmount = AmountSearch.matches(tx.amount, q)
                if (!(matchTitle || matchNote || matchCat || matchAmount)) return@filter false
            }
            true
        }
    }

    val spentTotal = remember(filteredMonthTxns) {
        filteredMonthTxns.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    }
    val receivedTotal = remember(filteredMonthTxns) {
        filteredMonthTxns.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    }

    val groupedByDay = remember(filteredMonthTxns) {
        filteredMonthTxns
            .sortedByDescending { it.timestampMillis }
            .groupBy { KharchaFormatters.toLocalDate(it.timestampMillis, state.zoneId) }
            .toSortedMap(compareByDescending { it })
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = KharchaColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Filters", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = {
                            selectedCategories = emptySet()
                            selectedMethods = emptySet()
                        }
                    ) { Text("Clear", color = KharchaColors.Link) }
                }
                Spacer(Modifier.height(10.dp))
                Text("Categories", fontSize = 13.sp, color = KharchaColors.TextMuted, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    KharchaCategory.entries.forEach { cat ->
                        val sel = cat.id in selectedCategories
                        FilterChip(
                            selected = sel,
                            onClick = {
                                selectedCategories = if (sel) selectedCategories - cat.id else selectedCategories + cat.id
                            },
                            label = { Text(cat.shortName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KharchaColors.Primary,
                                selectedLabelColor = Color.White,
                                containerColor = KharchaColors.Bg,
                                labelColor = KharchaColors.Ink
                            )
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Payment method", fontSize = 13.sp, color = KharchaColors.TextMuted, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KharchaPaymentMethod.entries.forEach { method ->
                        val sel = method in selectedMethods
                        FilterChip(
                            selected = sel,
                            onClick = {
                                selectedMethods = if (sel) selectedMethods - method else selectedMethods + method
                            },
                            label = { Text(method.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KharchaColors.Primary,
                                selectedLabelColor = Color.White,
                                containerColor = KharchaColors.Bg,
                                labelColor = KharchaColors.Ink
                            )
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                KharchaPrimaryButton(text = "Apply filters", onClick = { showFilterSheet = false })
            }
        }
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
                    text = "Transactions",
                    style = MaterialTheme.typography.headlineMedium,
                    color = KharchaColors.Ink
                )
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (selectedCategories.isNotEmpty() || selectedMethods.isNotEmpty()) {
                        KharchaColors.Primary
                    } else {
                        KharchaColors.Surface
                    },
                    border = BorderStroke(1.dp, KharchaColors.Border),
                    onClick = { showFilterSheet = true }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Filter transactions",
                            tint = if (selectedCategories.isNotEmpty() || selectedMethods.isNotEmpty()) {
                                KharchaColors.Accent
                            } else {
                                KharchaColors.Ink
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search transactions", color = KharchaColors.Placeholder, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = KharchaColors.Placeholder)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = KharchaColors.Surface,
                    unfocusedContainerColor = KharchaColors.Surface,
                    focusedBorderColor = KharchaColors.Primary,
                    unfocusedBorderColor = KharchaColors.Border,
                    focusedTextColor = KharchaColors.Ink,
                    unfocusedTextColor = KharchaColors.Ink,
                    cursorColor = KharchaColors.Primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            )
        }

        // Filter chips + Month picker
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TypeFilter.entries.forEach { option ->
                    val sel = typeFilter == option
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (sel) KharchaColors.Primary else KharchaColors.Surface,
                        border = if (sel) null else BorderStroke(1.dp, KharchaColors.Border),
                        onClick = { typeFilter = option }
                    ) {
                        Text(
                            text = option.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sel) Color.White else KharchaColors.Ink,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Box {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = KharchaColors.Surface,
                        border = BorderStroke(1.dp, KharchaColors.Border),
                        onClick = { showMonthMenu = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = KharchaFormatters.formatMonthShort(state.selectedMonth),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KharchaColors.Ink
                            )
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Pick month",
                                tint = KharchaColors.Ink,
                                modifier = Modifier.size(16.dp)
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

        // Spent / Received summary tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KharchaCard(
                    modifier = Modifier.weight(1f),
                    radius = 18.dp,
                    paddingHorizontal = 16.dp,
                    paddingVertical = 14.dp
                ) {
                    Text("Spent", fontSize = 13.sp, color = KharchaColors.TextMuted)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = KharchaFormatters.formatINR(spentTotal),
                        fontFamily = DisplayFont,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = KharchaColors.Ink
                    )
                }
                KharchaCard(
                    modifier = Modifier.weight(1f),
                    radius = 18.dp,
                    paddingHorizontal = 16.dp,
                    paddingVertical = 14.dp
                ) {
                    Text("Received", fontSize = 13.sp, color = KharchaColors.TextMuted)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = KharchaFormatters.formatINR(receivedTotal),
                        fontFamily = DisplayFont,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = KharchaColors.Income
                    )
                }
            }
        }

        if (groupedByDay.isEmpty()) {
            item {
                KharchaEmptyState(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No transactions found",
                    subtitle = "Try another filter or month, or add a new expense.",
                    actionLabel = "Add expense",
                    onAction = onAddExpense
                )
            }
        } else {
            groupedByDay.forEach { (date, dayTxns) ->
                val dayNet = dayTxns.sumOf { if (it.type == TxType.INCOME) it.amount else -it.amount }
                item(key = "hdr_$date") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = KharchaFormatters.formatDayHeader(date, state.today),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KharchaColors.TextMuted
                        )
                        Text(
                            text = KharchaFormatters.formatSignedNet(dayNet),
                            fontFamily = DisplayFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (dayNet > 0) KharchaColors.Income else KharchaColors.TextMuted
                        )
                    }
                }
                item(key = "grp_$date") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = KharchaColors.Surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            dayTxns.forEachIndexed { idx, tx ->
                              // Keyed by id: without it the swipe state belongs to the slot, so after
                              // a delete the next row inherits "dismissed" and shows as a red strip.
                              key(tx.id) {
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { value ->
                                        if (value == SwipeToDismissBoxValue.EndToStart) {
                                            onDeleteWithUndo(tx)
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                )
                                SwipeToDismissBox(
                                    state = dismissState,
                                    enableDismissFromStartToEnd = false,
                                    backgroundContent = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(KharchaColors.DangerBar.copy(alpha = 0.14f))
                                                .padding(end = 20.dp),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete",
                                                tint = KharchaColors.DangerText
                                            )
                                        }
                                    },
                                    content = {
                                        val isToday = date == state.today
                                        val secondPart = if (isToday) {
                                            KharchaFormatters.formatTime(tx.timestampMillis, state.zoneId)
                                        } else {
                                            tx.paymentMethod.label
                                        }
                                        KharchaTransactionRow(
                                            transaction = tx,
                                            metaText = "${tx.category.displayName} · $secondPart",
                                            onClick = { onEditTransaction(tx) }
                                        )
                                    }
                                )
                              }
                                if (idx < dayTxns.lastIndex) {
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
}
