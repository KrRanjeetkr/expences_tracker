package com.rupeeledger.app.kharcha.ui.add

import com.rupeeledger.app.kharcha.data.ReceiptStore
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.model.KharchaCategory
import com.rupeeledger.app.kharcha.model.KharchaPaymentMethod
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.TxType
import com.rupeeledger.app.kharcha.ui.components.KharchaPrimaryButton
import com.rupeeledger.app.kharcha.ui.components.KharchaSegmentedControl
import com.rupeeledger.app.ui.theme.DisplayFont
import com.rupeeledger.app.ui.theme.KharchaColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

/**
 * Exact Add / Edit Expense & Income modal matching screenshots/03-add-expense.png & design/AddExpense.dc.html.
 */
@Composable
fun AddExpenseScreen(
    existing: KharchaTransaction?,
    today: LocalDate,
    zoneId: ZoneId,
    onClose: () -> Unit,
    onSave: (KharchaTransaction) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val haptics = LocalHapticFeedback.current
    val isEditing = existing != null

    var type by remember(existing) { mutableStateOf(existing?.type ?: TxType.EXPENSE) }
    var amountStr by remember(existing) {
        mutableStateOf(
            existing?.amount?.let {
                // toPlainString: Double.toString() turns 12345678.5 into "1.23456785E7".
                java.math.BigDecimal(it).setScale(2, java.math.RoundingMode.HALF_UP)
                    .stripTrailingZeros().toPlainString()
            } ?: "0"
        )
    }
    var category by remember(existing) {
        mutableStateOf(existing?.category ?: KharchaCategory.FOOD)
    }
    var selectedDate by remember(existing) {
        mutableStateOf(
            existing?.let { KharchaFormatters.toLocalDate(it.timestampMillis, zoneId) } ?: today
        )
    }
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var note by remember(existing) { mutableStateOf(existing?.note.orEmpty()) }
    var paymentMethod by remember(existing) {
        mutableStateOf(existing?.paymentMethod ?: KharchaPaymentMethod.UPI)
    }
    var receiptUri by remember(existing) { mutableStateOf(existing?.receiptUri) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var showReceiptViewer by remember { mutableStateOf(false) }
    var importingReceipt by remember { mutableStateOf(false) }
    val receiptContext = LocalContext.current
    val receiptScope = rememberCoroutineScope()
    // The picker's content:// link only works until the app closes, so the photo is copied into
    // the app's own storage right away and that copy is what gets saved with the transaction.
    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            importingReceipt = true
            receiptScope.launch {
                val saved = ReceiptStore.import(receiptContext, uri)
                importingReceipt = false
                if (saved != null) {
                    receiptUri = saved
                } else {
                    Toast.makeText(receiptContext, "Couldn't read that photo. Try another one.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val pickReceipt = {
        receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }


    val numericAmount = amountStr.toDoubleOrNull() ?: 0.0
    val displayAmount = KharchaFormatters.formatKeypadDisplay(amountStr)
    val categories = KharchaCategory.forType(type)

    if (showDatePicker) {
        val initialMillis = selectedDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        // Future days are blocked: a spend dated later this month would count in totals but sit
        // outside the daily chart (which ends today), so the two would disagree.
        val lastAllowedUtcMillis = today.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= lastAllowedUtcMillis
                override fun isSelectableYear(year: Int) = year <= today.year
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            selectedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) { Text("OK", color = KharchaColors.Ink, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = KharchaColors.TextMuted)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showNoteDialog) {
        var tempTitle by remember { mutableStateOf(title) }
        var tempNote by remember { mutableStateOf(note) }
        var tempMethod by remember { mutableStateOf(paymentMethod) }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            containerColor = KharchaColors.Surface,
            title = { Text("Details", fontWeight = FontWeight.Bold, color = KharchaColors.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tempTitle,
                        onValueChange = { tempTitle = it },
                        label = { Text("Title (e.g., Lunch order)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tempNote,
                        onValueChange = { tempNote = it },
                        label = { Text("Note (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Payment method", fontSize = 12.sp, color = KharchaColors.TextMuted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KharchaPaymentMethod.entries.forEach { method ->
                            val sel = tempMethod == method
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (sel) KharchaColors.Primary else KharchaColors.Bg,
                                onClick = { tempMethod = method },
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = method.shortLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (sel) KharchaColors.Surface else KharchaColors.Ink,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        title = tempTitle
                        note = tempNote
                        paymentMethod = tempMethod
                        showNoteDialog = false
                    }
                ) { Text("Save", color = KharchaColors.Ink, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) {
                    Text("Cancel", color = KharchaColors.TextMuted)
                }
            }
        )
    }

    if (showDeleteConfirm && existing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = KharchaColors.Surface,
            title = { Text("Delete transaction?", fontWeight = FontWeight.Bold, color = KharchaColors.Ink) },
            text = {
                Text(
                    "Remove ${existing.title} (${KharchaFormatters.formatINR(existing.amount)})?",
                    color = KharchaColors.TextMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existing.id)
                    }
                ) { Text("Delete", color = KharchaColors.DangerText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = KharchaColors.TextMuted)
                }
            }
        )
    }

    // The form scrolls; the Save button is pinned below it, always visible and always above the
    // system navigation bar (on small screens it used to sit under the bar or below the fold).
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KharchaColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(44.dp)
                    .align(Alignment.CenterStart),
                shape = RoundedCornerShape(14.dp),
                color = KharchaColors.Surface,
                border = BorderStroke(1.dp, KharchaColors.Border),
                onClick = onClose
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = KharchaColors.Ink)
                }
            }

            Text(
                text = when {
                    isEditing && type == TxType.EXPENSE -> "Edit expense"
                    isEditing && type == TxType.INCOME -> "Edit income"
                    type == TxType.EXPENSE -> "Add expense"
                    else -> "Add income"
                },
                style = MaterialTheme.typography.titleMedium,
                color = KharchaColors.Ink,
                modifier = Modifier.align(Alignment.Center)
            )

            if (isEditing && onDelete != null) {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .align(Alignment.CenterEnd),
                    shape = RoundedCornerShape(14.dp),
                    color = KharchaColors.Surface,
                    border = BorderStroke(1.dp, KharchaColors.DangerBorder),
                    onClick = { showDeleteConfirm = true }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete transaction",
                            tint = KharchaColors.DangerText
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Expense | Income segmented toggle
        KharchaSegmentedControl(
            options = listOf("Expense", "Income"),
            selectedIndex = if (type == TxType.EXPENSE) 0 else 1,
            onSelect = { idx ->
                val next = if (idx == 0) TxType.EXPENSE else TxType.INCOME
                if (next != type) {
                    type = next
                    category = KharchaCategory.forType(next).first()
                }
            }
        )

        Spacer(Modifier.height(14.dp))

        // Giant Amount Display
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Amount",
                fontSize = 13.sp,
                color = KharchaColors.TextMuted
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "₹",
                    fontFamily = DisplayFont,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Medium,
                    color = KharchaColors.TextMuted,
                    modifier = Modifier.padding(end = 4.dp)
                )
                Text(
                    text = displayAmount,
                    style = MaterialTheme.typography.displayLarge,
                    color = KharchaColors.Ink,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = "Category",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = KharchaColors.Ink
        )
        Spacer(Modifier.height(10.dp))

        // 3-column category grid
        val rows = categories.chunked(3)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { rowCats ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowCats.forEach { cat ->
                        val selected = category == cat
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) cat.tint else KharchaColors.Surface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) cat.ink else KharchaColors.Border
                            ),
                            onClick = { category = cat }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = cat.displayName,
                                    tint = cat.ink,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = cat.shortName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KharchaColors.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(3 - rowCats.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Detail Row: Date | Add note | Camera receipt
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = KharchaColors.Surface,
                border = BorderStroke(1.dp, KharchaColors.Border),
                onClick = { showDatePicker = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.CalendarToday,
                        contentDescription = "Select date",
                        tint = KharchaColors.Ink,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = KharchaFormatters.formatDayHeader(selectedDate, today),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = KharchaColors.Ink,
                        maxLines = 1
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .weight(1.2f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = KharchaColors.Surface,
                border = BorderStroke(1.dp, KharchaColors.Border),
                onClick = { showNoteDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Add note",
                        tint = KharchaColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            title.isNotBlank() -> title
                            note.isNotBlank() -> note
                            else -> "Add note"
                        },
                        fontSize = 14.sp,
                        color = if (title.isBlank() && note.isBlank()) KharchaColors.Placeholder else KharchaColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ReceiptButton(
                receiptUri = receiptUri,
                importing = importingReceipt,
                onClick = { if (receiptUri != null) showReceiptViewer = true else pickReceipt() }
            )
        }

        Spacer(Modifier.height(14.dp))

        // Custom 3x4 Numeric Keypad
        val keypadRows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(".", "0", "DEL")
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            keypadRows.forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowKeys.forEach { key ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = KharchaColors.Surface,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                amountStr = KharchaFormatters.applyKeypadKey(amountStr, key)
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "DEL") {
                                    Icon(
                                        imageVector = Icons.Rounded.Backspace,
                                        contentDescription = "Backspace",
                                        tint = KharchaColors.Ink,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        fontFamily = DisplayFont,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = KharchaColors.Ink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
    }

    Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)) {
        val saveLabel = when {
            isEditing && type == TxType.EXPENSE -> "Update expense · ${KharchaFormatters.formatINR(numericAmount)}"
            isEditing && type == TxType.INCOME -> "Update income · ${KharchaFormatters.formatINR(numericAmount)}"
            type == TxType.EXPENSE -> "Save expense · ${KharchaFormatters.formatINR(numericAmount)}"
            else -> "Save income · ${KharchaFormatters.formatINR(numericAmount)}"
        }

        KharchaPrimaryButton(
            text = saveLabel,
            enabled = numericAmount > 0.0,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (numericAmount > 0.0) KharchaColors.Accent else KharchaColors.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            },
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                val ts = if (existing != null &&
                    KharchaFormatters.toLocalDate(existing.timestampMillis, zoneId) == selectedDate
                ) {
                    existing.timestampMillis
                } else {
                    selectedDate.atTime(LocalTime.now(zoneId)).atZone(zoneId).toInstant().toEpochMilli()
                }
                val saved = KharchaTransaction(
                    id = existing?.id ?: "tx_${UUID.randomUUID()}",
                    type = type,
                    title = title.trim().ifBlank { category.displayName },
                    categoryId = category.id,
                    amount = numericAmount,
                    currency = "INR",
                    paymentMethod = paymentMethod,
                    timestampMillis = ts,
                    note = note.trim(),
                    receiptUri = receiptUri,
                    recurringId = existing?.recurringId,
                    smsHash = existing?.smsHash
                )
                onSave(saved)
            }
        )

        Spacer(Modifier.height(10.dp))
    }
    }

    // Last, so it's drawn over the whole Add screen.
    if (showReceiptViewer && receiptUri != null) {
        ReceiptViewer(
            receiptUri = receiptUri!!,
            onReplace = { showReceiptViewer = false; pickReceipt() },
            onRemove = { receiptUri = null; showReceiptViewer = false },
            onDismiss = { showReceiptViewer = false }
        )
    }
}
