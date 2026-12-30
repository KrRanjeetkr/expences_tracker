package com.rupeeledger.app.kharcha.ui.profile

import com.rupeeledger.app.kharcha.ui.components.SmsDisclosureDialog
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.AccountCircle
import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.rupeeledger.app.BuildConfig
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.model.RecurringItem
import androidx.compose.material.icons.rounded.Add
import com.rupeeledger.app.kharcha.ui.components.KharchaPrimaryButton
import com.rupeeledger.app.kharcha.data.RecurringSchedule
import com.rupeeledger.app.kharcha.model.TxType
import com.rupeeledger.app.kharcha.ui.KharchaAppState
import com.rupeeledger.app.kharcha.ui.components.BiometricLockHelper
import com.rupeeledger.app.kharcha.ui.components.CategoryIconTile
import com.rupeeledger.app.kharcha.ui.components.KharchaToggle
import com.rupeeledger.app.ui.theme.DisplayFont
import com.rupeeledger.app.ui.theme.KharchaColors
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Exact Profile & Settings screen matching screenshots/07-profile.png & design/Profile.dc.html.
 */
@Composable
fun ProfileScreen(
    state: KharchaAppState,
    onBack: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onUpdateMonthlyBudget: (Double) -> Unit,
    onToggleDailyReminder: (Boolean) -> Unit,
    onToggleWeeklySummary: (Boolean) -> Unit = {},
    onToggleMonthlySummary: (Boolean) -> Unit = {},
    onSetAppLock: (Boolean) -> Unit,
    onExportCsv: ((android.net.Uri) -> Unit) -> Unit,
    onDeleteRecurring: (String) -> Unit,
    onSaveRecurring: (RecurringItem) -> Unit,
    onSyncSmsInbox: () -> Unit,
    onSmsPermissionDenied: () -> Unit,
    onShowMessage: (String) -> Unit,
    onResetApp: () -> Unit,
    onBackUpNow: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onSignIn: () -> Unit = {},
    onSetSpendAlert: (Boolean) -> Unit = {},
    onSetSpendAlertPercent: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val settings = state.settings

    var showEditProfile by remember { mutableStateOf(false) }
    var showEditBudget by remember { mutableStateOf(false) }
    var showRecurringSheet by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showSpendPercentPicker by remember { mutableStateOf(false) }
    var showSmsDisclosure by remember { mutableStateOf(false) }

    val spendAlertPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onSetSpendAlert(true)
        else onShowMessage("Notifications are off for Kharcha. Turn them on in phone Settings to get spending alerts.")
    }

    if (showSpendPercentPicker) {
        AlertDialog(
            onDismissRequest = { showSpendPercentPicker = false },
            containerColor = KharchaColors.Surface,
            title = { Text("Remind me when I've spent", fontWeight = FontWeight.Bold, color = KharchaColors.Ink) },
            text = {
                Column {
                    com.rupeeledger.app.kharcha.data.SpendingAlert.PERCENT_CHOICES.forEach { pct ->
                        val selected = pct == settings.spendAlertPercent
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSetSpendAlertPercent(pct)
                                    showSpendPercentPicker = false
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (pct == 100) "All of my income" else "$pct% of my income",
                                fontSize = 16.sp,
                                color = KharchaColors.Ink,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = KharchaColors.Primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpendPercentPicker = false }) { Text("Close", color = KharchaColors.Ink) }
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            containerColor = KharchaColors.Surface,
            title = { Text("Sign out of Google?", fontWeight = FontWeight.Bold, color = KharchaColors.Ink) },
            text = {
                Text(
                    "Your entries stay on this phone. Backups to Google Drive pause until you sign in again.",
                    color = KharchaColors.TextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = { showSignOutConfirm = false; onSignOut() }) {
                    Text("Sign out", color = KharchaColors.DangerText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel", color = KharchaColors.Ink) }
            }
        )
    }
    var pendingDeleteRecurring by remember { mutableStateOf<RecurringItem?>(null) }
    // null = closed; NEW_RECURRING = blank form; otherwise the item being edited.
    var recurringForm by remember { mutableStateOf<RecurringItem?>(null) }

    // Without this, the system Back gesture on Profile skipped the in-app back and closed the app.
    BackHandler(onBack = onBack)

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggleDailyReminder(true)
        else onShowMessage("Notifications are off for Kharcha. Turn them on in phone Settings to get reminders.")
    }

    val weeklyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggleWeeklySummary(true)
        else onShowMessage("Notifications are off for Kharcha. Turn them on in phone Settings to get summaries.")
    }

    val monthlyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggleMonthlySummary(true)
        else onShowMessage("Notifications are off for Kharcha. Turn them on in phone Settings to get summaries.")
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { res ->
        if (res[Manifest.permission.READ_SMS] == true) onSyncSmsInbox() else onSmsPermissionDenied()
    }

    if (showSmsDisclosure) {
        SmsDisclosureDialog(
            onAllow = {
                showSmsDisclosure = false
                smsPermissionLauncher.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS))
            },
            onNotNow = { showSmsDisclosure = false }
        )
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(settings.userName) }
        var email by remember { mutableStateOf(settings.userEmail) }
        val nameValid = name.isNotBlank()
        val emailValid = email.isBlank() || Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            containerColor = KharchaColors.Surface,
            title = { Text("Edit profile", fontWeight = FontWeight.Bold, color = KharchaColors.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= MAX_NAME_LENGTH) name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        isError = !nameValid
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        singleLine = true,
                        isError = !emailValid,
                        supportingText = if (!emailValid) {
                            { Text("Enter a valid email address") }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = nameValid && emailValid,
                    onClick = { onUpdateProfile(name.trim(), email.trim()); showEditProfile = false }
                ) {
                    Text(
                        "Save",
                        color = if (nameValid && emailValid) KharchaColors.Ink else KharchaColors.TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) {
                    Text("Cancel", color = KharchaColors.TextMuted)
                }
            }
        )
    }

    if (showEditBudget) {
        var budgetText by remember { mutableStateOf(settings.monthlyBudget.toLong().toString()) }
        val budgetValue = budgetText.toDoubleOrNull()?.takeIf { it > 0 }
        AlertDialog(
            onDismissRequest = { showEditBudget = false },
            containerColor = KharchaColors.Surface,
            title = { Text("Monthly budget", fontWeight = FontWeight.Bold, color = KharchaColors.Ink) },
            text = {
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = {
                        if (it.length <= MAX_BUDGET_DIGITS && it.all { ch -> ch.isDigit() }) budgetText = it
                    },
                    label = { Text("Limit (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = budgetValue != null,
                    onClick = {
                        budgetValue?.let(onUpdateMonthlyBudget)
                        showEditBudget = false
                    }
                ) {
                    Text(
                        "Save",
                        color = if (budgetValue != null) KharchaColors.Ink else KharchaColors.TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditBudget = false }) {
                    Text("Cancel", color = KharchaColors.TextMuted)
                }
            }
        )
    }

    if (showRecurringSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRecurringSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = KharchaColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Recurring payments (${state.recurring.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = KharchaColors.Ink
                )
                Spacer(Modifier.height(12.dp))
                if (state.recurring.isEmpty()) {
                    Text(
                        "Nothing yet. Add rent, EMIs, subscriptions or salary once and Kharcha adds them on their day every month.",
                        fontSize = 14.sp,
                        color = KharchaColors.TextMuted
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height((state.recurring.size * 68).coerceAtMost(380).dp)
                    ) {
                        items(state.recurring, key = { it.id }) { item ->
                            RecurringRow(
                                item = item,
                                // Due-today items are added the moment they're saved or the app opens.
                                nextDue = RecurringSchedule.nextDueDate(item, state.today, includeToday = false),
                                today = state.today,
                                onEdit = { recurringForm = item },
                                onDelete = { pendingDeleteRecurring = item }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                KharchaPrimaryButton(
                    text = "Add recurring payment",
                    onClick = { recurringForm = NEW_RECURRING },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = KharchaColors.Accent)
                    }
                )
            }
        }
    }

    recurringForm?.let { editing ->
        RecurringFormDialog(
            existing = editing.takeIf { it !== NEW_RECURRING },
            today = state.today,
            onSave = { onSaveRecurring(it); recurringForm = null },
            onDismiss = { recurringForm = null }
        )
    }

    pendingDeleteRecurring?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRecurring = null },
            containerColor = KharchaColors.Surface,
            title = { Text("Remove \"${item.title}\"?", fontWeight = FontWeight.Bold, color = KharchaColors.Ink) },
            text = {
                Text(
                    "Past entries stay as they are.",
                    color = KharchaColors.TextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = { onDeleteRecurring(item.id); pendingDeleteRecurring = null }) {
                    Text("Remove", color = KharchaColors.DangerText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRecurring = null }) {
                    Text("Cancel", color = KharchaColors.TextMuted)
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = KharchaColors.Surface,
            title = { Text("Reset Kharcha?", fontWeight = FontWeight.Bold, color = KharchaColors.Ink) },
            text = {
                val what = if (state.transactions.isEmpty()) "your budgets and settings"
                else "${entriesLabel(state.transactions.size)}, budgets and settings"
                Text(
                    "This deletes $what from this phone. There's no undo, so export a CSV first if you want a copy.",
                    color = KharchaColors.TextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = { showResetConfirm = false; onResetApp() }) {
                    Text("Delete all", color = KharchaColors.DangerText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Keep my data", color = KharchaColors.Ink)
                }
            }
        )
    }

    val spentThisMonth = remember(state.transactions, state.currentMonth, state.zoneId) {
        state.transactions
            .filter {
                it.type == TxType.EXPENSE &&
                    YearMonth.from(KharchaFormatters.toLocalDate(it.timestampMillis, state.zoneId)) == state.currentMonth
            }
            .sumOf { it.amount }
    }
    val firstEntryMonth = remember(state.transactions, state.zoneId) {
        state.transactions.minOfOrNull { it.timestampMillis }
            ?.let { YearMonth.from(KharchaFormatters.toLocalDate(it, state.zoneId)) }
    }
    // Spending limit is income-based now: this month's income × spend-alert percent (see home card).
    val spendLimit = state.homeSnapshot.budget
    val budgetFraction = if (spendLimit > 0) (spentThisMonth / spendLimit).toFloat() else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KharchaColors.Bg),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp)
    ) {
        item {
            IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = KharchaColors.Ink)
            }
        }

        // Who you are. Sits on the page, not in a card, so it reads as the page's subject.
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(KharchaColors.Primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = settings.initials,
                        fontFamily = DisplayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = KharchaColors.Accent
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settings.userName,
                        fontFamily = DisplayFont,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = KharchaColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            firstEntryMonth != null ->
                                "${entriesLabel(state.transactions.size)} since ${KharchaFormatters.formatMonthYear(firstEntryMonth)}"
                            settings.userEmail.isNotBlank() -> settings.userEmail
                            else -> "No entries yet"
                        },
                        fontSize = 13.sp,
                        color = KharchaColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = { showEditProfile = true }) {
                    Text("Edit", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = KharchaColors.Ink)
                }
            }
        }

        item {
            SettingsGroup(title = "Money") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSpendPercentPicker = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RowIcon(Icons.Rounded.TrackChanges)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Spending limit",
                                fontSize = 15.sp,
                                color = KharchaColors.Ink
                            )
                            Text(
                                "${settings.spendAlertPercent}% of this month's income",
                                fontSize = 12.sp,
                                color = KharchaColors.TextMuted
                            )
                        }
                        Text(
                            if (spendLimit > 0) KharchaFormatters.formatINR(spendLimit) else "Add income",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (spendLimit > 0) KharchaColors.Ink else KharchaColors.TextMuted
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    // A quiet hint of where the month stands, right where you'd change the number.
                    Box(
                        modifier = Modifier
                            .padding(start = 34.dp)
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(KharchaColors.TrackLight)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(budgetFraction.coerceIn(0f, 1f))
                                .height(4.dp)
                                .background(if (budgetFraction > 1f) KharchaColors.DangerBar else KharchaColors.Primary)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${KharchaFormatters.formatINR(spentThisMonth)} spent in ${KharchaFormatters.formatFullMonth(state.currentMonth)}",
                        fontSize = 12.sp,
                        color = if (budgetFraction > 1f) KharchaColors.DangerText else KharchaColors.TextMuted,
                        modifier = Modifier.padding(start = 34.dp)
                    )
                }
                SettingsDivider()
                SettingsToggleItem(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Income alert",
                    detail = if (settings.spendAlert) "Above ${settings.spendAlertPercent}% spent" else null,
                    checked = settings.spendAlert,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            spendAlertPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onSetSpendAlert(enable)
                        }
                    }
                )
                if (settings.spendAlert) {
                    SettingsRowItem(
                        icon = Icons.Rounded.Percent,
                        title = "Remind me at",
                        valueText = if (settings.spendAlertPercent >= 100) "All of income" else "${settings.spendAlertPercent}% of income",
                        onClick = { showSpendPercentPicker = true }
                    )
                    Text(
                        text = "After each payment, if this month's spending is past this share of this month's income.",
                        fontSize = 12.sp,
                        color = KharchaColors.TextMuted,
                        modifier = Modifier.padding(start = 60.dp, end = 16.dp, bottom = 12.dp)
                    )
                }
                SettingsDivider()
                SettingsRowItem(
                    icon = Icons.Rounded.Repeat,
                    title = "Recurring payments",
                    valueText = if (state.recurring.isEmpty()) "None" else state.recurring.size.toString(),
                    onClick = { showRecurringSheet = true }
                )
                SettingsDivider()
                SettingsRowItem(
                    icon = Icons.Rounded.Language,
                    title = "Currency",
                    valueText = "₹ INR",
                    onClick = null
                )
            }
        }

        item {
            SettingsGroup(title = "On this phone") {
                SettingsToggleItem(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "Daily summary",
                    detail = if (settings.dailyReminder) formatReminderTime(settings.reminderTime) else null,
                    checked = settings.dailyReminder,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val ok = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (ok) onToggleDailyReminder(true)
                            else notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onToggleDailyReminder(enable)
                        }
                    }
                )
                SettingsDivider()
                SettingsToggleItem(
                    icon = Icons.Rounded.DateRange,
                    title = "Weekly summary",
                    detail = if (settings.weeklySummary) "Sun 9:30 PM" else null,
                    checked = settings.weeklySummary,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            weeklyPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onToggleWeeklySummary(enable)
                        }
                    }
                )
                SettingsDivider()
                SettingsToggleItem(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Monthly summary",
                    detail = if (settings.monthlySummary) "1st, 10 AM" else null,
                    checked = settings.monthlySummary,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            monthlyPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onToggleMonthlySummary(enable)
                        }
                    }
                )
                SettingsDivider()
                SettingsToggleItem(
                    icon = Icons.Rounded.Security,
                    title = "App lock",
                    checked = settings.appLock,
                    onCheckedChange = { enable ->
                        val activity = context.findFragmentActivity()
                        val canAuth = activity != null && BiometricLockHelper.canAuthenticate(activity)
                        when {
                            activity != null && canAuth -> BiometricLockHelper.prompt(
                                activity = activity,
                                title = if (enable) "Turn on App lock" else "Turn off App lock",
                                subtitle = "Use your fingerprint or screen lock",
                                onSuccess = { onSetAppLock(enable) },
                                onError = {}
                            )
                            // No biometric/screen lock set up: the lock could never be enforced,
                            // so don't pretend it's on.
                            enable -> onShowMessage("Set a screen lock or fingerprint on your phone first")
                            // Lock is on but the device can no longer authenticate: let the user turn it off.
                            else -> onSetAppLock(false)
                        }
                    }
                )
                if (BuildConfig.ENABLE_SMS_SYNC) {
                    SettingsDivider()
                    SettingsRowItem(
                        icon = Icons.Rounded.Sync,
                        title = "Read bank SMS",
                        valueText = if (state.isSmsSyncing) "Reading…" else null,
                        onClick = {
                            if (state.isSmsSyncing) return@SettingsRowItem
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.READ_SMS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onSyncSmsInbox()
                            else showSmsDisclosure = true
                        }
                    )
                }
                SettingsDivider()
                SettingsRowItem(
                    icon = Icons.Rounded.Download,
                    title = "Export as CSV",
                    valueText = if (state.transactions.isEmpty()) null else entriesLabel(state.transactions.size),
                    onClick = {
                        if (state.transactions.isEmpty()) {
                            onShowMessage("Nothing to export yet")
                            return@SettingsRowItem
                        }
                        onExportCsv { uri ->
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, "Export Kharcha CSV"))
                        }
                    }
                )
            }
        }

        item {
            SettingsGroup(title = "Google account") {
                if (settings.googleEmail.isBlank()) {
                    // Local-only (signed out / skipped): offer sign-in to turn on Drive backup.
                    SettingsRowItem(
                        icon = Icons.Rounded.CloudOff,
                        title = "Sign in to back up",
                        valueText = "Off",
                        onClick = onSignIn
                    )
                    Text(
                        text = "Your entries are saved on this phone. Sign in with Google to back them up to your private Drive folder.",
                        fontSize = 13.sp,
                        color = KharchaColors.TextMuted,
                        modifier = Modifier.padding(start = 60.dp, end = 16.dp, bottom = 12.dp)
                    )
                } else {
                    SettingsRowItem(
                        icon = Icons.Rounded.AccountCircle,
                        title = settings.googleEmail,
                        onClick = null
                    )
                    SettingsDivider()
                    SettingsRowItem(
                        icon = if (settings.backupError.isBlank()) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        title = "Back up now",
                        valueText = backupLabel(settings.lastBackupAt),
                        onClick = onBackUpNow
                    )
                    if (settings.backupError.isNotBlank()) {
                        Text(
                            text = settings.backupError,
                            fontSize = 13.sp,
                            color = KharchaColors.DangerText,
                            modifier = Modifier.padding(start = 60.dp, end = 16.dp, bottom = 12.dp)
                        )
                    }
                    SettingsDivider()
                    SettingsRowItem(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        title = "Sign out",
                        onClick = { showSignOutConfirm = true }
                    )
                }
            }
        }

        // Destructive action stays plain and out of the way: no card, no icon, just the words.
        item {
            Column(modifier = Modifier.padding(top = 28.dp)) {
                Text(
                    text = "Reset app",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KharchaColors.DangerText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showResetConfirm = true }
                        .padding(horizontal = 4.dp, vertical = 10.dp)
                )
                Text(
                    text = "Kharcha ${BuildConfig.VERSION_NAME}",
                    fontSize = 12.sp,
                    color = KharchaColors.Placeholder,
                    modifier = Modifier.padding(start = 4.dp, top = 12.dp)
                )
            }
        }
    }
}

private const val MAX_NAME_LENGTH = 40
private const val MAX_BUDGET_DIGITS = 9

/** LocalContext can be a ContextWrapper (e.g. themed); unwrap to the hosting FragmentActivity. */
private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

/** "21:00" -> "9:00 PM". Falls back to the raw value if it can't be parsed. */
private fun formatReminderTime(raw: String): String =
    runCatching {
        LocalTime.parse(raw).format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
    }.getOrDefault(raw)

/** "Not yet", "Today 5:40 PM", "Yesterday", or "12 Dec". */
private fun backupLabel(at: Long): String {
    if (at <= 0L) return "Not yet"
    val zone = java.time.ZoneId.systemDefault()
    val time = java.time.Instant.ofEpochMilli(at).atZone(zone)
    val days = java.time.temporal.ChronoUnit.DAYS.between(time.toLocalDate(), java.time.LocalDate.now(zone))
    return when (days) {
        0L -> "Today " + java.time.format.DateTimeFormatter.ofPattern("h:mm a").format(time)
        1L -> "Yesterday"
        else -> java.time.format.DateTimeFormatter.ofPattern("d MMM").format(time)
    }
}

private fun entriesLabel(count: Int): String = if (count == 1) "1 entry" else "$count entries"

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 24.dp)) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = KharchaColors.TextMuted,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = KharchaColors.Surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = KharchaColors.Divider,
        thickness = 1.dp,
        // Starts where the text starts, not at the icon.
        modifier = Modifier.padding(start = 50.dp)
    )
}

/** Plain outline icon, no coloured tile behind it. */
@Composable
private fun RowIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = KharchaColors.TextMuted,
        modifier = Modifier
            .padding(end = 14.dp)
            .size(20.dp)
    )
}

/**
 * A settings row. Pass [onClick] = null for read-only rows: they get no ripple and no chevron,
 * so nothing looks tappable that isn't.
 */
@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    valueText: String? = null,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RowIcon(icon)
        Text(
            text = title,
            fontSize = 15.sp,
            color = KharchaColors.Ink,
            modifier = Modifier.weight(1f)
        )
        if (valueText != null) {
            Text(
                text = valueText,
                fontSize = 14.sp,
                color = KharchaColors.TextMuted,
                maxLines = 1
            )
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = KharchaColors.Axis,
                modifier = Modifier
                    .padding(start = 2.dp)
                    .size(20.dp)
            )
        } else {
            Spacer(Modifier.width(4.dp))
        }
    }
}

/** A switch row. The whole row is the tap target, not just the small toggle. */
@Composable
private fun SettingsToggleItem(
    icon: ImageVector,
    title: String,
    detail: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RowIcon(icon)
        Text(
            text = title,
            fontSize = 15.sp,
            color = KharchaColors.Ink,
            modifier = Modifier.weight(1f)
        )
        if (detail != null) {
            Text(text = detail, fontSize = 14.sp, color = KharchaColors.TextMuted)
            Spacer(Modifier.width(4.dp))
        }
        KharchaToggle(
            checked = checked,
            contentDescription = title,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun RecurringRow(
    item: RecurringItem,
    nextDue: java.time.LocalDate,
    today: java.time.LocalDate,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KharchaColors.Bg)
            .clickable(onClick = onEdit)
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconTile(category = item.category, size = 36.dp, radius = 10.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = KharchaColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Day ${item.dayOfMonth} · next " +
                    if (nextDue == today) "today" else KharchaFormatters.formatDayMonth(nextDue),
                fontSize = 12.sp,
                color = KharchaColors.TextMuted
            )
        }
        Text(
            text = KharchaFormatters.formatSigned(item.amount, item.type),
            fontFamily = DisplayFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (item.type == TxType.INCOME) KharchaColors.Income else KharchaColors.Ink
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove ${item.title}", tint = KharchaColors.TextMuted)
        }
    }
}

/** Marker for "create a new one" in the recurring form state. */
private val NEW_RECURRING = RecurringItem(id = "", title = "", categoryId = "", amount = 0.0, dayOfMonth = 1)
