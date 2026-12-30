package com.rupeeledger.app.kharcha.ui

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rupeeledger.app.data.reminder.ReminderScheduler
import com.rupeeledger.app.data.reminder.WeeklySummaryScheduler
import com.rupeeledger.app.data.reminder.MonthlySummaryScheduler
import com.rupeeledger.app.kharcha.data.BudgetCardStats
import com.rupeeledger.app.kharcha.data.ClockProvider
import com.rupeeledger.app.kharcha.data.KharchaFormatters
import com.rupeeledger.app.kharcha.data.KharchaRepository
import com.rupeeledger.app.kharcha.data.KharchaStats
import com.rupeeledger.app.kharcha.data.MonthStatsSnapshot
import com.rupeeledger.app.kharcha.model.KharchaBudget
import com.rupeeledger.app.kharcha.model.KharchaSettings
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.MonthSummary
import com.rupeeledger.app.kharcha.model.RecurringItem
import com.rupeeledger.app.kharcha.model.StatsChartType
import com.rupeeledger.app.kharcha.model.StatsPeriod
import com.rupeeledger.app.kharcha.model.TxType
import com.rupeeledger.app.kharcha.backup.BackupManager
import com.rupeeledger.app.kharcha.backup.DriveBackup
import com.rupeeledger.app.kharcha.backup.GoogleAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

data class KharchaAppState(
    val isReady: Boolean = false,
    val isSmsSyncing: Boolean = false,
    val settings: KharchaSettings = KharchaSettings(),
    val today: LocalDate = LocalDate.of(2026, 12, 22),
    val currentMonth: YearMonth = YearMonth.of(2026, 12),
    val selectedMonth: YearMonth = YearMonth.of(2026, 12),
    val selectedPeriod: StatsPeriod = StatsPeriod.MONTH,
    val zoneId: ZoneId = ZoneId.of("Asia/Kolkata"),
    val transactions: List<KharchaTransaction> = emptyList(),
    val budgets: List<KharchaBudget> = emptyList(),
    val monthHistory: List<MonthSummary> = emptyList(),
    val recurring: List<RecurringItem> = emptyList(),
    val homeSnapshot: MonthStatsSnapshot = KharchaStats.computeMonthSnapshot(
        emptyList(), emptyList(), YearMonth.of(2026, 12), LocalDate.of(2026, 12, 22), 0.0
    ),
    val statsSnapshot: MonthStatsSnapshot = homeSnapshot,
    val budgetCards: List<BudgetCardStats> = emptyList()
)

@HiltViewModel
class KharchaMainViewModel @Inject constructor(
    private val repository: KharchaRepository,
    private val backupManager: BackupManager,
    @ApplicationContext private val appContext: Context,
    val clock: ClockProvider
) : ViewModel() {

    /** Where the login page is: idle, waiting on Google, an error, or offering a Drive restore. */
    sealed interface SignInUi {
        data object Idle : SignInUi
        data object Working : SignInUi
        data class Failed(val message: String) : SignInUi
        data class OfferRestore(
            val profile: GoogleAuth.Profile,
            val token: String,
            val fileId: String,
            val backedUpAt: Long
        ) : SignInUi
    }

    private val _signIn = MutableStateFlow<SignInUi>(SignInUi.Idle)
    val signIn: StateFlow<SignInUi> = _signIn.asStateFlow()

    // A skipped (local-only) user tapped "Sign in" in Profile: force the login page back on. Not
    // persisted — it only re-opens login within this session; signing in or cancelling clears it.
    private val _wantSignIn = MutableStateFlow(false)
    val wantSignIn: StateFlow<Boolean> = _wantSignIn.asStateFlow()

    fun requestSignIn() { _wantSignIn.value = true }

    /** "Skip for now": use the app locally, no Google sign-in. Also cancels a re-sign-in attempt. */
    fun skipSignIn() {
        _wantSignIn.value = false
        viewModelScope.launch { repository.setSkippedSignIn(true) }
    }

    fun onSignInStarted() { _signIn.value = SignInUi.Working }

    fun onSignInFailed(error: Throwable) {
        android.util.Log.w("KharchaAuth", "Sign-in failed", error)
        _signIn.value = SignInUi.Failed(GoogleAuth.describe(error))
    }

    fun onSignInCancelled() {
        _signIn.value = SignInUi.Idle
        _wantSignIn.value = false
    }

    /** Google said yes. If this phone is empty and Drive has a backup, offer to bring it back. */
    fun onGoogleAuthorized(token: String?) {
        if (token == null) { _signIn.value = SignInUi.Failed("Google didn't return access. Try again."); return }
        _signIn.value = SignInUi.Working
        viewModelScope.launch {
            try {
                val profile = GoogleAuth.fetchProfile(token)
                val remote = if (repository.hasNoUserData()) DriveBackup.find(token) else null
                if (remote != null) {
                    _signIn.value = SignInUi.OfferRestore(profile, token, remote.id, remote.modifiedAtMillis)
                } else {
                    finishSignIn(profile)
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                onSignInFailed(e)
            }
        }
    }

    fun restoreFromDrive() {
        val offer = _signIn.value as? SignInUi.OfferRestore ?: return
        _signIn.value = SignInUi.Working
        viewModelScope.launch {
            try {
                repository.restoreBackupJson(DriveBackup.download(offer.token, offer.fileId))
                finishSignIn(offer.profile)
                _toast.emit("Your data is back from Google Drive")
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _signIn.value = SignInUi.Failed("Couldn't restore the backup. " + GoogleAuth.describe(e))
            }
        }
    }

    fun skipRestore() {
        val offer = _signIn.value as? SignInUi.OfferRestore ?: return
        viewModelScope.launch { finishSignIn(offer.profile) }
    }

    private suspend fun finishSignIn(profile: GoogleAuth.Profile) {
        val current = state.value.settings
        if (current.userName == KharchaSettings().userName || current.userName.isBlank()) {
            repository.updateProfile(profile.name, profile.email)
        } else {
            repository.updateProfile(current.userName, profile.email)
        }
        repository.setGoogleAccount(profile.email)
        BackupManager.scheduleDaily(appContext)
        BackupManager.requestSoon(appContext)
        _signIn.value = SignInUi.Idle
        _wantSignIn.value = false
    }

    fun setSpendAlert(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSpendAlert(enabled)
            _toast.emit(if (enabled) "Income alert on" else "Income alert off")
        }
    }

    fun setSpendAlertPercent(percent: Int) {
        viewModelScope.launch { repository.setSpendAlertPercent(percent) }
    }

    fun backUpNow() {
        viewModelScope.launch {
            _toast.emit(
                when (backupManager.backUpNow()) {
                    BackupManager.Outcome.DONE -> "Backed up to Google Drive"
                    BackupManager.Outcome.NOTHING_TO_BACK_UP -> "Nothing to back up yet"
                    BackupManager.Outcome.NEEDS_SIGN_IN -> "Sign out and sign in again to keep backing up"
                    BackupManager.Outcome.RETRY_LATER -> "Backup failed, will retry when online"
                }
            )
        }
    }

    /** Signs out of Google on this phone. Local data stays; backups stop until the next sign-in. */
    fun signOut() {
        viewModelScope.launch {
            BackupManager.cancelAll(appContext)
            repository.setGoogleAccount("")
            // Clear the skip flag too, so signing out always returns to the login page.
            repository.setSkippedSignIn(false)
            appUnlocked = false
        }
    }

    private val selectedMonthFlow = MutableStateFlow(clock.currentMonth())
    private val selectedPeriodFlow = MutableStateFlow(StatsPeriod.MONTH)
    private val readyFlow = MutableStateFlow(false)
    private val smsSyncingFlow = MutableStateFlow(false)

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val toast = _toast.asSharedFlow()

    // Replay-on-resume for live-SMS toasts: events that arrive while the app is backgrounded are
    // held (newest message, plus a count of any others) and surfaced when it returns to the
    // foreground, instead of firing into a hidden UI where the user would never see them. These
    // fields are touched only from the main thread — the viewModelScope collector and the
    // onEnterForeground/onLeaveForeground callbacks all run on Dispatchers.Main — so no extra
    // synchronization is needed.
    private var inForeground = false
    private var pendingBackgroundToast: String? = null
    private var pendingBackgroundCount = 0

    // Parsed-but-unsaved SMS transactions awaiting the user's review. Non-empty => show the review sheet.
    private val _smsReview = MutableStateFlow<List<KharchaTransaction>>(emptyList())
    val smsReview: StateFlow<List<KharchaTransaction>> = _smsReview.asStateFlow()

    val zoneId: ZoneId get() = clock.zoneId

    init {
        // No seeded/demo data: the app starts empty and fills only from real transactions & SMS.
        readyFlow.value = true
        viewModelScope.launch { runCatching { repository.carryBudgetsForward(clock.currentMonth()) } }
        addDueRecurring(announce = true)
        viewModelScope.launch { runCatching { repository.cleanUpReceipts() } }
        // Saved locally first (Room); then a Drive copy shortly after any change, when signed in.
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(repository.transactions, repository.budgets, repository.recurring) { t, b, r ->
                Triple(t, b, r)
            }.drop(1).collect {
                if (repository.settings.first().googleEmail.isNotBlank()) BackupManager.requestSoon(appContext)
            }
        }
        viewModelScope.launch {
            if (repository.settings.first().googleEmail.isNotBlank()) BackupManager.scheduleDaily(appContext)
        }
        viewModelScope.launch {
            repository.liveSmsEvents.collect { tx ->
                val message = liveSmsToastMessage(tx)
                if (inForeground) {
                    _toast.emit(message)
                } else {
                    // App isn't visible: hold the newest event for replay on resume.
                    pendingBackgroundToast = message
                    pendingBackgroundCount++
                }
            }
        }
    }

    private fun liveSmsToastMessage(tx: KharchaTransaction): String {
        val kind = if (tx.type == TxType.INCOME) "Credit" else "Debit"
        val signed = KharchaFormatters.formatSigned(tx.amount, tx.type)
        return "New $kind SMS · $signed (${tx.title})"
    }

    /** Call from the UI on ON_START: replay any live-SMS toast that arrived while backgrounded. */
    /**
     * App-lock state lives here, in memory only: it survives rotation (the ViewModel does) but
     * not process death, and [onActivityStarted] re-locks after [RELOCK_AFTER_MS] away.
     */
    var appUnlocked by mutableStateOf(false)
    private var stoppedAtElapsed = 0L

    fun onActivityStopped() {
        stoppedAtElapsed = SystemClock.elapsedRealtime()
    }

    fun onActivityStarted() {
        val away = SystemClock.elapsedRealtime() - stoppedAtElapsed
        if (stoppedAtElapsed > 0L && away > RELOCK_AFTER_MS && state.value.settings.appLock) {
            appUnlocked = false
        }
        stoppedAtElapsed = 0L
    }

    fun onEnterForeground() {
        // The app may sit in memory across midnight; check again whenever it comes back.
        addDueRecurring(announce = true)
        inForeground = true
        val pending = pendingBackgroundToast ?: return
        val others = pendingBackgroundCount - 1
        pendingBackgroundToast = null
        pendingBackgroundCount = 0
        val message = if (others > 0) "$pending  ·  +$others more while away" else pending
        viewModelScope.launch { _toast.emit(message) }
    }

    /** Call from the UI on ON_STOP: hold live-SMS toasts until the app returns to the foreground. */
    fun onLeaveForeground() {
        inForeground = false
    }

    val state: StateFlow<KharchaAppState> = combine(
        combine(repository.transactions, repository.budgets, repository.monthHistory) { tx, b, h -> Triple(tx, b, h) },
        combine(repository.recurring, repository.settings, readyFlow) { r, s, ready -> Triple(r, s, ready) },
        selectedMonthFlow,
        selectedPeriodFlow,
        smsSyncingFlow
    ) { (tx, budgets, history), (recurring, settings, ready), selectedMonth, period, syncing ->
        val today = clock.today()
        val currentMonth = clock.currentMonth()
        // Budget is no longer a fixed number: it is this month's income × the user's spend-alert
        // percent (default 70%, changeable in Profile). No income yet → 0, and the card prompts for it.
        val homeBudget = KharchaStats.incomeBasedBudget(tx, currentMonth, settings.spendAlertPercent, clock.zoneId)
        val statsBudget = KharchaStats.incomeBasedBudget(tx, selectedMonth, settings.spendAlertPercent, clock.zoneId)
        val homeSnap = KharchaStats.computeMonthSnapshot(
            allTransactions = tx,
            monthHistory = history,
            month = currentMonth,
            today = today,
            monthlyBudget = homeBudget,
            zoneId = clock.zoneId
        )
        val statsSnap = KharchaStats.computeStatsSnapshot(
            period = period,
            allTransactions = tx,
            monthHistory = history,
            month = selectedMonth,
            today = today,
            monthlyBudget = statsBudget,
            zoneId = clock.zoneId
        )
        val budgetCards = KharchaStats.computeBudgetCards(
            budgets = budgets,
            transactions = tx,
            month = currentMonth,
            zoneId = clock.zoneId
        )
        KharchaAppState(
            isReady = ready,
            isSmsSyncing = syncing,
            settings = settings,
            today = today,
            currentMonth = currentMonth,
            selectedMonth = selectedMonth,
            selectedPeriod = period,
            zoneId = clock.zoneId,
            transactions = tx,
            budgets = budgets,
            monthHistory = history,
            recurring = recurring,
            homeSnapshot = homeSnap,
            statsSnapshot = statsSnap,
            budgetCards = budgetCards
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KharchaAppState()
    )

    fun completeOnboarding() {
        viewModelScope.launch { repository.setHasOnboarded(true) }
    }

    fun selectMonth(month: YearMonth) {
        selectedMonthFlow.value = month
    }

    fun selectStatsPeriod(period: StatsPeriod) {
        selectedPeriodFlow.value = period
    }

    fun selectStatsChartType(type: StatsChartType) {
        viewModelScope.launch { repository.setStatsChartType(type) }
    }

    fun saveTransaction(tx: KharchaTransaction, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.saveTransaction(tx)
            onDone?.invoke()
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    fun saveBudget(budget: KharchaBudget) {
        viewModelScope.launch {
            repository.saveBudget(budget)
            _toast.emit("Budget saved")
        }
    }

    fun deleteBudget(id: String) {
        viewModelScope.launch {
            repository.deleteBudget(id)
            _toast.emit("Budget deleted")
        }
    }

    /** Adds any recurring payments that are due; runs on launch, on return to the app, and after a save. */
    private fun addDueRecurring(announce: Boolean) {
        viewModelScope.launch {
            val added = runCatching { repository.addDueRecurring(clock.today(), clock.zoneId) }.getOrDefault(emptyList())
            if (announce && added.isNotEmpty()) {
                _toast.emit(
                    if (added.size == 1) "Added ${added.first().title} (recurring)"
                    else "Added ${added.size} recurring payments"
                )
            }
        }
    }

    fun saveRecurring(item: RecurringItem) {
        viewModelScope.launch {
            repository.saveRecurring(item)
            _toast.emit("Recurring payment saved")
            addDueRecurring(announce = true)
        }
    }

    fun deleteRecurring(id: String) {
        viewModelScope.launch {
            repository.deleteRecurring(id)
            _toast.emit("Recurring payment removed")
        }
    }

    fun updateProfile(name: String, email: String) {
        viewModelScope.launch {
            repository.updateProfile(name, email)
            _toast.emit("Profile updated")
        }
    }

    fun updateMonthlyBudget(limit: Double) {
        viewModelScope.launch {
            repository.setMonthlyBudget(limit)
            _toast.emit("Monthly budget updated")
        }
    }

    fun toggleDailyReminder(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            repository.setDailyReminder(enabled)
            if (enabled) {
                ReminderScheduler.scheduleDaily(context, hour = 21, minute = 0)
                _toast.emit("Daily summary set for 9:00 PM")
            } else {
                ReminderScheduler.cancelDaily(context)
                _toast.emit("Daily summary turned off")
            }
        }
    }

    /**
     * Keeps the AlarmManager alarm in step with the saved setting. The reminder defaults to ON, but
     * previously the alarm was only armed when the user flipped the toggle (or on reboot), so a fresh
     * install showed "Daily reminder: on" while no reminder ever fired. Scheduling is idempotent
     * (FLAG_UPDATE_CURRENT), so calling this on every launch is safe.
     */
    fun syncDailyReminder(context: Context, settings: KharchaSettings) {
        val appContext = context.applicationContext
        if (settings.weeklySummary) WeeklySummaryScheduler.schedule(appContext)
        else WeeklySummaryScheduler.cancel(appContext)
        if (settings.monthlySummary) MonthlySummaryScheduler.schedule(appContext)
        else MonthlySummaryScheduler.cancel(appContext)
        if (settings.dailyReminder) {
            val parts = settings.reminderTime.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 21
            val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            ReminderScheduler.scheduleDaily(appContext, hour = hour, minute = minute)
        } else {
            ReminderScheduler.cancelDaily(appContext)
        }
    }

    fun toggleWeeklySummary(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            repository.setWeeklySummary(enabled)
            if (enabled) {
                WeeklySummaryScheduler.schedule(appContext)
                _toast.emit("Weekly summary set for Sundays, 9:30 PM")
            } else {
                WeeklySummaryScheduler.cancel(appContext)
                _toast.emit("Weekly summary turned off")
            }
        }
    }

    fun toggleMonthlySummary(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            repository.setMonthlySummary(enabled)
            if (enabled) {
                MonthlySummaryScheduler.schedule(appContext)
                _toast.emit("Monthly summary set for the 1st, 10:00 AM")
            } else {
                MonthlySummaryScheduler.cancel(appContext)
                _toast.emit("Monthly summary turned off")
            }
        }
    }

    /** Surfaces a one-off message (e.g. a denied permission) through the shared snackbar. */
    fun showMessage(message: String) {
        viewModelScope.launch { _toast.emit(message) }
    }

    fun setAppLock(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAppLock(enabled)
            _toast.emit(if (enabled) "App lock enabled" else "App lock disabled")
        }
    }

    fun clearUnreadNotification() {
        viewModelScope.launch { repository.clearUnreadNotification() }
    }

    fun importSmsText(rawText: String, senderHint: String = "SHARED_SMS") {
        viewModelScope.launch {
            try {
                val batch = repository.parseTextForReview(rawText, senderHint, clock.nowMillis())
                if (batch.items.isNotEmpty()) {
                    _smsReview.value = batch.items
                } else {
                    _toast.emit("No new bank/UPI transaction found in text")
                }
            } catch (e: Exception) {
                _toast.emit("Couldn't read SMS text: ${e.message ?: "Unknown error"}")
            }
        }
    }

    fun syncSmsInbox(silentIfEmpty: Boolean = false) {
        if (smsSyncingFlow.value) return
        viewModelScope.launch {
            smsSyncingFlow.value = true
            try {
                val batch = repository.parseInboxForReview()
                when {
                    batch.items.isNotEmpty() -> _smsReview.value = batch.items
                    !silentIfEmpty -> _toast.emit("Scanned ${batch.scannedCount} SMS · 0 new transactions found")
                }
            } catch (e: Exception) {
                if (!silentIfEmpty) {
                    _toast.emit("SMS sync failed: ${e.message ?: "Unknown error"}")
                }
            } finally {
                smsSyncingFlow.value = false
            }
        }
    }

    /** Saves the transactions the user kept in the review sheet. */
    fun confirmSmsReview(selected: List<KharchaTransaction>) {
        viewModelScope.launch {
            val offered = _smsReview.value
            _smsReview.value = emptyList()
            val selectedIds = selected.map { it.id }.toSet()
            runCatching { repository.ignoreSmsTransactions(offered.filter { it.id !in selectedIds }) }
            if (selected.isEmpty()) return@launch
            try {
                val inserted = repository.commitReviewedTransactions(selected)
                _toast.emit(
                    if (inserted > 0) "Added $inserted transaction(s) from SMS"
                    else "Those were already saved"
                )
            } catch (e: Exception) {
                _toast.emit("Couldn't save: ${e.message ?: "Unknown error"}")
            }
        }
    }

    /** Cancel / swipe-away means "not now": the same SMS are offered again on the next sync. */
    fun dismissSmsReview() {
        _smsReview.value = emptyList()
    }

    /** Surfaced when the user declines the SMS permission so the Sync action is never silent. */
    /** "Not now" on the SMS disclosure: stop opening it by itself on every launch. */
    fun dismissSmsPrompt() {
        viewModelScope.launch { repository.setSmsPromptDismissed() }
    }

    fun onSmsPermissionDenied() {
        viewModelScope.launch {
            _toast.emit("Kharcha can't read SMS yet. Allow it in phone Settings to pick up bank messages.")
        }
    }

    fun exportCsv(onUriReady: (Uri) -> Unit) {
        viewModelScope.launch {
            try {
                val uri = repository.exportCsvShareUri()
                onUriReady(uri)
            } catch (e: Exception) {
                _toast.emit("Export failed: ${e.message ?: "Unknown error"}")
            }
        }
    }

    fun resetApp(onResetDone: () -> Unit) {
        viewModelScope.launch {
            repository.resetAllData()
            onResetDone()
        }
    }

    private companion object {
        const val RELOCK_AFTER_MS = 60_000L
    }
}
