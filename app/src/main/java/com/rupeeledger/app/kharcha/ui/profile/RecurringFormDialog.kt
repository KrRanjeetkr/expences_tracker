package com.rupeeledger.app.kharcha.ui.profile

import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.data.RecurringSchedule
import com.rupeeledger.app.kharcha.model.KharchaCategory
import com.rupeeledger.app.kharcha.model.RecurringItem
import com.rupeeledger.app.kharcha.model.TxType
import com.rupeeledger.app.kharcha.ui.components.KharchaSegmentedControl
import com.rupeeledger.app.ui.theme.KharchaColors
import java.time.LocalDate

private const val MAX_TITLE_LENGTH = 40
private const val MAX_AMOUNT_DIGITS = 9

/**
 * Create or edit a recurring payment: what it is, how much, and which day of the month it lands.
 * Saving hands back a [RecurringItem]; due occurrences are then added as normal transactions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurringFormDialog(
    existing: RecurringItem?,
    today: LocalDate,
    onSave: (RecurringItem) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(existing?.type ?: TxType.EXPENSE) }
    var category by remember { mutableStateOf(existing?.category ?: KharchaCategory.BILLS) }
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var amountText by remember {
        mutableStateOf(
            existing?.amount?.let {
                java.math.BigDecimal(it).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            }.orEmpty()
        )
    }
    var dayText by remember { mutableStateOf((existing?.dayOfMonth ?: today.dayOfMonth).toString()) }

    val focusManager = LocalFocusManager.current
    val amount = amountText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val day = dayText.toIntOrNull()?.takeIf { it in 1..31 }
    val canSave = amount != null && day != null

    // Preview of when it next lands, so "day 5" on the 28th clearly means next month.
    val draft = day?.let {
        RecurringItem(
            id = existing?.id ?: RecurringSchedule.newId(today),
            title = title.trim().ifBlank { category.displayName },
            categoryId = category.id,
            amount = amount ?: 0.0,
            dayOfMonth = it,
            type = type
        )
    }
    val nextLabel = draft?.let {
        // A new item due today is added on save. An existing one has had this month's entry added
        // already (it's added as soon as it falls due), so its preview starts from tomorrow.
        val next = RecurringSchedule.nextDueDate(it, today, includeToday = existing == null)
        val whenText = if (next == today) "today" else KharchaFormatters.formatDayMonth(next)
        val shortMonthNote = if (it.dayOfMonth > 28) " · last day in shorter months" else ""
        "Next one: $whenText$shortMonthNote"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KharchaColors.Surface,
        title = {
            Text(
                if (existing == null) "New recurring payment" else "Edit recurring payment",
                fontWeight = FontWeight.Bold,
                color = KharchaColors.Ink
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KharchaSegmentedControl(
                    options = listOf("Expense", "Income"),
                    selectedIndex = if (type == TxType.EXPENSE) 0 else 1,
                    onSelect = { idx ->
                        val newType = if (idx == 0) TxType.EXPENSE else TxType.INCOME
                        if (newType != type) {
                            type = newType
                            category = KharchaCategory.forType(newType).first()
                        }
                    }
                )

                // Wrapped, not scrolled sideways: the default (Bills) sat off-screen and looked unselected.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KharchaCategory.forType(type).forEach { cat ->
                        CategoryPill(cat, selected = cat == category, onClick = { category = cat })
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= MAX_TITLE_LENGTH) title = it },
                    label = { Text("Name (e.g. Rent, Netflix, SIP)") },
                    placeholder = { Text(category.displayName) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { v ->
                        val ok = v.count { it == '.' } <= 1 && v.all { it.isDigit() || it == '.' } &&
                            v.substringBefore('.').length <= MAX_AMOUNT_DIGITS && v.substringAfter('.', "").length <= 2
                        if (ok) amountText = v
                    },
                    label = { Text("Amount (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
                )

                OutlinedTextField(
                    value = dayText,
                    onValueChange = { v -> if (v.length <= 2 && v.all { it.isDigit() }) dayText = v },
                    label = { Text("Day of the month (1–31)") },
                    singleLine = true,
                    isError = dayText.isNotEmpty() && day == null,
                    supportingText = {
                        Text(
                            when {
                                dayText.isNotEmpty() && day == null -> "Enter a day from 1 to 31"
                                nextLabel != null -> nextLabel
                                else -> "Added automatically on this day every month"
                            }
                        )
                    },
                    // The keyboard covers the Save button on most phones; its tick closes the keyboard.
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = { draft?.let(onSave) }
            ) {
                Text(
                    "Save",
                    color = if (canSave) KharchaColors.Primary else KharchaColors.TextMuted,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = KharchaColors.TextMuted)
            }
        }
    )
}

@Composable
private fun CategoryPill(category: KharchaCategory, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) category.tint else KharchaColors.Surface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) category.ink else KharchaColors.Border,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(category.icon, contentDescription = null, tint = category.ink, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(category.shortName, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = KharchaColors.Ink)
    }
}
