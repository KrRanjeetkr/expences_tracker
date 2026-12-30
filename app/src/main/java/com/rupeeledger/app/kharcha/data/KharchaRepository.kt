package com.rupeeledger.app.kharcha.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.rupeeledger.app.data.sms.SmsParser
import com.rupeeledger.app.data.sms.SmsReader
import com.rupeeledger.app.di.IoDispatcher
import com.rupeeledger.app.domain.model.PaymentMode
import com.rupeeledger.app.domain.model.SyncResult
import com.rupeeledger.app.domain.model.TransactionCategory
import com.rupeeledger.app.domain.model.TransactionType
import com.rupeeledger.app.kharcha.model.KharchaBudget
import com.rupeeledger.app.kharcha.model.KharchaCategory
import com.rupeeledger.app.kharcha.model.KharchaPaymentMethod
import com.rupeeledger.app.kharcha.model.KharchaSettings
import com.rupeeledger.app.kharcha.model.KharchaTransaction
import com.rupeeledger.app.kharcha.model.MonthSummary
import com.rupeeledger.app.kharcha.model.RecurringItem
import com.rupeeledger.app.kharcha.model.StatsChartType
import com.rupeeledger.app.kharcha.model.TxType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.first
import androidx.room.withTransaction
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class SmsSyncReport(
    val scannedCount: Int,
    val parsedCount: Int,
    val insertedCount: Int,
    val debitCount: Int,
    val creditCount: Int,
    val skippedDuplicates: Int
)

/** Parsed-but-not-yet-saved SMS transactions, surfaced for the user to review before committing. */
data class SmsReviewBatch(
    val scannedCount: Int,
    val items: List<KharchaTransaction>
)

@Singleton
class KharchaRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: KharchaDatabase,
    private val preferences: KharchaPreferences,
    private val smsParser: SmsParser,
    private val smsReader: SmsReader,
    private val clock: ClockProvider,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    val transactions: Flow<List<KharchaTransaction>> =
        database.txDao().observeAll().map { list -> list.map { it.toDomain() } }

    val budgets: Flow<List<KharchaBudget>> =
        database.budgetDao().observeAll().map { list -> list.map { it.toDomain() } }

    val monthHistory: Flow<List<MonthSummary>> =
        database.monthHistoryDao().observeAll().map { list -> list.map { it.toDomain() } }

    val recurring: Flow<List<RecurringItem>> =
        database.recurringDao().observeAll().map { list -> list.map { it.toDomain() } }

    val settings: Flow<KharchaSettings> = preferences.settings

    // Unlimited buffer so a burst of incoming SMS never drops an in-app toast: trySend always
    // succeeds and never blocks the broadcast receiver, while the single ViewModel collector drains
    // it and applies backpressure downstream. Events are small/infrequent, and the system
    // notification path (SmsAlertNotifier) is independent of this stream.
    private val _liveSmsEvents = Channel<KharchaTransaction>(capacity = Channel.UNLIMITED)
    val liveSmsEvents: Flow<KharchaTransaction> = _liveSmsEvents.receiveAsFlow()

    suspend fun getTransactionById(id: String): KharchaTransaction? = withContext(ioDispatcher) {
        database.txDao().getById(id)?.toDomain()
    }

    suspend fun saveTransaction(tx: KharchaTransaction) = withContext(ioDispatcher) {
        val isNew = database.txDao().getById(tx.id) == null
        database.txDao().upsert(tx.toEntity())
        // Only a new payment is "a payment just made"; editing an old one shouldn't ping.
        if (isNew) checkSpendingAlert(listOf(tx))
    }

    /**
     * After new payments are saved: if this month's spending is now above the user's limit
     * (default 70%) of this month's income, show the reminder. Back-dated entries for an
     * earlier month don't alert. Works from the SMS receiver too, with the app closed.
     */
    private suspend fun checkSpendingAlert(newTransactions: List<KharchaTransaction>) {
        val settings = preferences.settings.first()
        if (!settings.spendAlert || settings.googleEmail.isBlank()) return
        val thisMonth = clock.currentMonth()
        val payment = newTransactions
            .filter { it.type == com.rupeeledger.app.kharcha.model.TxType.EXPENSE }
            .filter { SpendingAlert.monthOf(it, clock.zoneId) == thisMonth }
            .maxByOrNull { it.timestampMillis } ?: return
        val all = database.txDao().getAllOnce().map { it.toDomain() }
        val status = SpendingAlert.check(all, thisMonth, clock.zoneId, settings.spendAlertPercent) ?: return
        com.rupeeledger.app.data.reminder.SpendingAlertNotifier.show(context, status, payment)
    }

    /** This week's (Monday to Sunday) numbers for the Sunday summary notification. */
    suspend fun weekSummary(): WeeklySummary.Summary = withContext(ioDispatcher) {
        val all = database.txDao().getAllOnce().map { it.toDomain() }
        WeeklySummary.compute(all, clock.today(), clock.zoneId)
    }

    suspend fun setWeeklySummary(enabled: Boolean) = preferences.setWeeklySummary(enabled)

    /** The month that just ended, for the summary sent on the 1st. */
    suspend fun lastMonthSummary(): MonthlySummary.Summary = withContext(ioDispatcher) {
        val all = database.txDao().getAllOnce().map { it.toDomain() }
        val month = clock.currentMonth().minusMonths(1)
        // Same income-based rule as the home card: last month's income × the spend-alert percent.
        val budget = KharchaStats.incomeBasedBudget(all, month, preferences.settings.first().spendAlertPercent, clock.zoneId)
        MonthlySummary.compute(all, month, clock.zoneId, budget)
    }

    suspend fun setMonthlySummary(enabled: Boolean) = preferences.setMonthlySummary(enabled)

    suspend fun setSmsPromptDismissed() = preferences.setSmsPromptDismissed()

    /** Today's numbers for the evening summary notification. */
    suspend fun todaySummary(): DailySummary.Summary = withContext(ioDispatcher) {
        val all = database.txDao().getAllOnce().map { it.toDomain() }
        DailySummary.compute(all, clock.today(), clock.zoneId)
    }

    suspend fun setSpendAlert(enabled: Boolean) = preferences.setSpendAlert(enabled)
    suspend fun setSpendAlertPercent(percent: Int) = preferences.setSpendAlertPercent(percent)

    suspend fun deleteTransaction(id: String) = withContext(ioDispatcher) {
        // Remember a deleted SMS entry so the next inbox sync doesn't bring it straight back.
        database.txDao().getById(id)?.smsHash?.let { preferences.ignoreSmsHashes(listOf(it)) }
        database.txDao().deleteById(id)
    }

    /** Marks review-sheet items the user left unticked or dismissed, so they aren't offered again. */
    suspend fun ignoreSmsTransactions(transactions: List<KharchaTransaction>) = withContext(ioDispatcher) {
        preferences.ignoreSmsHashes(transactions.mapNotNull { it.smsHash })
    }

    /**
     * Hashes already stored or ignored. An SMS seen live (broadcast) and later in the inbox can be
     * stamped a few seconds apart and land in neighbouring minutes, so each message is also
     * checked against the minute before and after (see [isKnownSms]).
     */
    private suspend fun knownSmsHashes(): MutableSet<String> =
        (database.txDao().getAllSmsHashes() + preferences.ignoredSmsHashes()).toHashSet()

    private fun isKnownSms(parsed: com.rupeeledger.app.domain.model.Transaction, known: Set<String>): Boolean {
        val body = parsed.rawSmsBody ?: return parsed.smsHash in known
        return listOf(-60_000L, 0L, 60_000L).any { shift ->
            com.rupeeledger.app.data.sms.SmsHashGenerator.generate(parsed.timestampMillis + shift, parsed.amount, body) in known
        }
    }

    suspend fun saveBudget(budget: KharchaBudget) = withContext(ioDispatcher) {
        database.budgetDao().upsert(budget.toEntity())
    }

    /**
     * Budgets are stored per month. On the first open of a new month with none set, the latest
     * earlier month's category limits are copied forward (as new rows), so limits don't vanish
     * every 1st. Runs at most once per month, so budgets deleted later in the month (even all of
     * them) stay deleted instead of being copied back on the next launch.
     */
    suspend fun carryBudgetsForward(month: java.time.YearMonth) = withContext(ioDispatcher) {
        val all = database.budgetDao().observeAll().first()
        val monthStr = month.toString()
        if (monthStr in preferences.budgetCarriedMonths()) return@withContext
        preferences.markBudgetCarried(monthStr)
        if (all.any { it.month == monthStr }) return@withContext
        val previous = all.filter { it.month < monthStr }.maxOfOrNull { it.month } ?: return@withContext
        val copies = all.filter { it.month == previous }.map {
            it.copy(id = "bud_${it.categoryId}_$monthStr", month = monthStr)
        }
        database.budgetDao().upsertAll(copies)
    }

    suspend fun deleteBudget(id: String) = withContext(ioDispatcher) {
        database.budgetDao().deleteById(id)
    }

    suspend fun saveRecurring(item: RecurringItem) = withContext(ioDispatcher) {
        database.recurringDao().upsert(item.toEntity())
    }

    private val recurringMutex = kotlinx.coroutines.sync.Mutex()

    /**
     * Adds every recurring payment that has fallen due (on its day, catching up missed months) as
     * a normal transaction, exactly once. Each occurrence's key is remembered, so deleting the
     * generated entry doesn't bring it back. Returns the transactions added.
     */
    suspend fun addDueRecurring(today: java.time.LocalDate, zoneId: java.time.ZoneId): List<KharchaTransaction> =
        withContext(ioDispatcher) {
            recurringMutex.withLock {
                val items = database.recurringDao().observeAll().first().map { it.toDomain() }
                if (items.isEmpty()) return@withLock emptyList()
                val done = preferences.recurringDoneKeys()
                val due = items.flatMap { item ->
                    RecurringSchedule.dueDates(item, today)
                        .map { date -> item to date }
                        .filter { (i, date) -> RecurringSchedule.occurrenceKey(i.id, date) !in done }
                }
                if (due.isEmpty()) return@withLock emptyList()
                val txs = due.map { (item, date) ->
                    KharchaTransaction(
                        id = RecurringSchedule.occurrenceKey(item.id, date),
                        type = item.type,
                        title = item.title,
                        categoryId = item.categoryId,
                        amount = item.amount,
                        timestampMillis = date.atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli(),
                        note = "Recurring · every month on day ${item.dayOfMonth}",
                        recurringId = item.id
                    )
                }
                val rowIds = database.txDao().insertAllIgnore(txs.map { it.toEntity() })
                preferences.markRecurringDone(txs.map { it.id })
                checkSpendingAlert(txs.filterIndexed { i, _ -> rowIds.getOrNull(i) != -1L })
                txs
            }
        }

    suspend fun deleteRecurring(id: String) = withContext(ioDispatcher) {
        database.recurringDao().deleteById(id)
    }

    suspend fun setHasOnboarded(value: Boolean) = preferences.setHasOnboarded(value)
    suspend fun setGoogleAccount(email: String) = preferences.setGoogleAccount(email)
    suspend fun setSkippedSignIn(value: Boolean) = preferences.setSkippedSignIn(value)
    suspend fun updateProfile(name: String, email: String) = preferences.updateProfile(name, email)
    suspend fun setMonthlyBudget(limit: Double) = preferences.setMonthlyBudget(limit)
    suspend fun setDailyReminder(enabled: Boolean) = preferences.setDailyReminder(enabled)
    suspend fun setAppLock(enabled: Boolean) = preferences.setAppLock(enabled)
    suspend fun setStatsChartType(type: StatsChartType) = preferences.setStatsChartType(type)
    suspend fun clearUnreadNotification() = preferences.setUnreadNotification(false)

    suspend fun resetAllData() = withContext(ioDispatcher) {
        database.txDao().clearAll()
        database.budgetDao().clearAll()
        database.monthHistoryDao().clearAll()
        database.recurringDao().clearAll()
        preferences.resetAll(keepSeedFlag = true)
        ReceiptStore.deleteAll(context)
    }

    /** True when there's nothing worth backing up (a fresh install or a reset). */
    suspend fun hasNoUserData(): Boolean = withContext(ioDispatcher) {
        database.txDao().getAllOnce().isEmpty() &&
            database.budgetDao().observeAll().first().isEmpty() &&
            database.recurringDao().observeAll().first().isEmpty()
    }

    /** Everything in the local database plus settings, as the JSON kept in Google Drive. */
    suspend fun exportBackupJson(): String = withContext(ioDispatcher) {
        val o = org.json.JSONObject()
        o.put("app", "kharcha").put("format", 1).put("createdAt", System.currentTimeMillis())
        o.put("transactions", org.json.JSONArray().apply {
            database.txDao().getAllOnce().forEach { t ->
                put(org.json.JSONObject()
                    .put("id", t.id).put("type", t.type).put("title", t.title)
                    .put("categoryId", t.categoryId).put("amount", t.amount).put("currency", t.currency)
                    .put("paymentMethod", t.paymentMethod).put("timestampMillis", t.timestampMillis)
                    .put("note", t.note)
                    .put("hasReceipt", t.receiptUri != null)
                    .put("recurringId", t.recurringId ?: org.json.JSONObject.NULL)
                    .put("smsHash", t.smsHash ?: org.json.JSONObject.NULL))
            }
        })
        o.put("budgets", org.json.JSONArray().apply {
            database.budgetDao().observeAll().first().forEach { b ->
                put(org.json.JSONObject().put("id", b.id).put("categoryId", b.categoryId).put("month", b.month).put("limit", b.limitAmount))
            }
        })
        o.put("recurring", org.json.JSONArray().apply {
            database.recurringDao().observeAll().first().forEach { r ->
                put(org.json.JSONObject().put("id", r.id).put("title", r.title).put("categoryId", r.categoryId)
                    .put("amount", r.amount).put("dayOfMonth", r.dayOfMonth).put("type", r.type))
            }
        })
        o.put("monthHistory", org.json.JSONArray().apply {
            database.monthHistoryDao().observeAll().first().forEach { h ->
                put(org.json.JSONObject().put("month", h.month).put("income", h.income).put("expenses", h.expenses)
                    .put("note", h.note ?: org.json.JSONObject.NULL)
                    .put("spentByDay22", h.spentByDay22 ?: org.json.JSONObject.NULL))
            }
        })
        o.put("settings", org.json.JSONObject().apply {
            preferences.snapshotForBackup().forEach { (k, v) ->
                put(k, if (v is Set<*>) org.json.JSONArray(v.toList()) else v)
            }
        })
        o.toString()
    }

    /**
     * Replaces local data with a Drive backup. Receipt photos aren't in the backup (only the
     * fact that an entry had one), so restored entries come back without the photo.
     */
    suspend fun restoreBackupJson(json: String) = withContext(ioDispatcher) {
        val o = org.json.JSONObject(json)
        require(o.optString("app") == "kharcha") { "Not a Kharcha backup" }
        fun org.json.JSONObject.str(k: String): String? = if (isNull(k)) null else optString(k)
        fun org.json.JSONObject.dbl(k: String): Double? = if (isNull(k) || !has(k)) null else getDouble(k)
        val tx = o.optJSONArray("transactions") ?: org.json.JSONArray()
        val budgets = o.optJSONArray("budgets") ?: org.json.JSONArray()
        val recurring = o.optJSONArray("recurring") ?: org.json.JSONArray()
        val history = o.optJSONArray("monthHistory") ?: org.json.JSONArray()
        database.withTransaction {
            database.txDao().clearAll()
            database.budgetDao().clearAll()
            database.recurringDao().clearAll()
            database.monthHistoryDao().clearAll()
            database.txDao().insertAllIgnore((0 until tx.length()).map { i ->
                val t = tx.getJSONObject(i)
                KharchaTxEntity(
                    id = t.getString("id"), type = t.getString("type"), title = t.getString("title"),
                    categoryId = t.getString("categoryId"), amount = t.getDouble("amount"),
                    currency = t.optString("currency", "INR"), paymentMethod = t.getString("paymentMethod"),
                    timestampMillis = t.getLong("timestampMillis"), note = t.optString("note"),
                    receiptUri = null, recurringId = t.str("recurringId"), smsHash = t.str("smsHash")
                )
            })
            database.budgetDao().upsertAll((0 until budgets.length()).map { i ->
                val b = budgets.getJSONObject(i)
                KharchaBudgetEntity(b.getString("id"), b.getString("categoryId"), b.getString("month"), b.getDouble("limit"))
            })
            database.recurringDao().upsertAll((0 until recurring.length()).map { i ->
                val r = recurring.getJSONObject(i)
                KharchaRecurringEntity(r.getString("id"), r.getString("title"), r.getString("categoryId"),
                    r.getDouble("amount"), r.getInt("dayOfMonth"), r.optString("type", "expense"))
            })
            database.monthHistoryDao().upsertAll((0 until history.length()).map { i ->
                val h = history.getJSONObject(i)
                KharchaMonthHistoryEntity(h.getString("month"), h.getDouble("income"), h.getDouble("expenses"),
                    h.str("note"), h.dbl("spentByDay22"))
            })
        }
        val s = o.optJSONObject("settings") ?: org.json.JSONObject()
        val values = mutableMapOf<String, Any?>()
        s.keys().forEach { k ->
            val v = s.get(k)
            values[k] = when (v) {
                is org.json.JSONArray -> (0 until v.length()).map { v.getString(it) }.toSet()
                is Number -> if (k == "monthlyBudget") v.toDouble() else v
                else -> v
            }
        }
        preferences.restoreFromBackup(values)
    }

    /** Removes receipt photos no saved transaction uses any more (deleted entries, unsaved drafts). */
    suspend fun cleanUpReceipts() = withContext(ioDispatcher) {
        val referenced = database.txDao().getAllOnce().mapNotNull { it.receiptUri }.toSet()
        ReceiptStore.deleteOrphans(context, referenced)
    }

    /**
     * Parses single or multiple pasted/shared bank SMS alerts (zero SMS permissions needed).
     */
    suspend fun importSmsText(
        rawText: String,
        senderHint: String = "SHARED_SMS",
        timestampMillis: Long = System.currentTimeMillis()
    ): SyncResult = withContext(ioDispatcher) {
        val chunks = rawText.split(Regex("\\n\\s*\\n+")).map { it.trim() }.filter { it.isNotEmpty() }
        val entities = chunks.mapNotNull { body ->
            val parsed = smsParser.parse(senderHint, body, timestampMillis) ?: return@mapNotNull null
            parsed.toKharchaEntity()
        }
        if (entities.isEmpty()) {
            return@withContext SyncResult(chunks.size, 0, 0, 0)
        }
        val results = database.txDao().insertAllIgnore(entities)
        val inserted = results.count { it != -1L }
        checkSpendingAlert(entities.filterIndexed { i, _ -> results.getOrNull(i) != -1L }.map { it.toDomain() })
        SyncResult(chunks.size, entities.size, inserted, entities.size - inserted)
    }

    /**
     * SMS are only ever read from the day the app was installed (local midnight of that day).
     * Older bank messages already sitting in the inbox are never imported, so a fresh install
     * starts with only "today onwards" money, and syncing never has to chew through years of SMS.
     */
    fun smsReadStartMillis(): Long {
        val installedAt = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        }.getOrNull()?.takeIf { it > 0L } ?: System.currentTimeMillis()
        val zone = java.time.ZoneId.systemDefault()
        return java.time.Instant.ofEpochMilli(installedAt).atZone(zone).toLocalDate()
            .atStartOfDay(zone).toInstant().toEpochMilli()
    }

    /**
     * Inserts already-parsed SMS transactions into Kharcha's Room DB (SHA-256 deduped)
     * and returns ONLY the newly inserted items so live notifications don't repeat.
     */
    suspend fun saveParsedSmsTransactions(
        parsed: List<com.rupeeledger.app.domain.model.Transaction>,
        emitLiveEvent: Boolean = false
    ): List<KharchaTransaction> = withContext(ioDispatcher) {
        val cutoff = smsReadStartMillis()
        val known = knownSmsHashes()
        val fresh = parsed.filter { it.timestampMillis >= cutoff && !isKnownSms(it, known) }
        if (fresh.isEmpty()) return@withContext emptyList()
        val entities = fresh.map { it.toKharchaEntity() }
        val rowIds = database.txDao().insertAllIgnore(entities)
        val inserted = entities.mapIndexedNotNull { idx, entity ->
            if (rowIds.getOrNull(idx) != -1L) entity.toDomain() else null
        }
        checkSpendingAlert(inserted)
        if (emitLiveEvent) {
            // trySend on an UNLIMITED channel always succeeds, so no toast event is dropped.
            inserted.forEach { _liveSmsEvents.trySend(it) }
        }
        inserted
    }

    /**
     * Reads the SMS inbox and parses each message WITHOUT saving, skipping any whose SHA-256
     * hash is already stored (or repeated within this batch). Used to drive the review sheet.
     */
    suspend fun parseInboxForReview(): SmsReviewBatch = withContext(ioDispatcher) {
        val raw = smsReader.readInboxMessages(sinceTimestampMillis = smsReadStartMillis())
        val existing = knownSmsHashes()
        // Never log message text: bank SMS are private and logcat is readable over USB.
        val items = raw.mapNotNull { msg ->
            val parsed = smsParser.parse(msg.sender, msg.body, msg.timestampMillis) ?: return@mapNotNull null
            if (isKnownSms(parsed, existing)) return@mapNotNull null
            val entity = parsed.toKharchaEntity()
            val hash = entity.smsHash
            if (hash != null && !existing.add(hash)) return@mapNotNull null
            entity.toDomain()
        }
        SmsReviewBatch(scannedCount = raw.size, items = items)
    }

    /**
     * Parses pasted/shared SMS text WITHOUT saving, deduped against stored hashes, for review.
     */
    suspend fun parseTextForReview(
        rawText: String,
        senderHint: String = "SHARED_SMS",
        timestampMillis: Long = System.currentTimeMillis()
    ): SmsReviewBatch = withContext(ioDispatcher) {
        val chunks = rawText.split(Regex("\\n\\s*\\n+")).map { it.trim() }.filter { it.isNotEmpty() }
        val existing = knownSmsHashes()
        val items = chunks.mapNotNull { body ->
            val parsed = smsParser.parse(senderHint, body, timestampMillis) ?: return@mapNotNull null
            val entity = parsed.toKharchaEntity()
            val hash = entity.smsHash
            if (hash != null && !existing.add(hash)) return@mapNotNull null
            entity.toDomain()
        }
        SmsReviewBatch(scannedCount = chunks.size, items = items)
    }

    /**
     * Saves the user-approved SMS transactions from the review sheet (SHA-256 deduped) and
     * returns how many rows were newly inserted.
     */
    suspend fun commitReviewedTransactions(
        transactions: List<KharchaTransaction>
    ): Int = withContext(ioDispatcher) {
        if (transactions.isEmpty()) return@withContext 0
        val rowIds = database.txDao().insertAllIgnore(transactions.map { it.toEntity() })
        checkSpendingAlert(transactions.filterIndexed { i, _ -> rowIds.getOrNull(i) != -1L })
        rowIds.count { it != -1L }
    }

    /**
     * Syncs SMS inbox (used in smsSync build flavor where READ_SMS is declared)
     * and returns separate Debit (Expense) and Credit (Income) counts.
     */
    suspend fun syncSmsInboxDetailed(): SmsSyncReport = withContext(ioDispatcher) {
        val raw = smsReader.readInboxMessages(sinceTimestampMillis = smsReadStartMillis())
        val parsed = raw.mapNotNull { msg ->
            smsParser.parse(msg.sender, msg.body, msg.timestampMillis)
        }
        if (parsed.isEmpty()) {
            return@withContext SmsSyncReport(raw.size, 0, 0, 0, 0, 0)
        }
        val inserted = saveParsedSmsTransactions(parsed)
        SmsSyncReport(
            scannedCount = raw.size,
            parsedCount = parsed.size,
            insertedCount = inserted.size,
            debitCount = inserted.count { it.type == TxType.EXPENSE },
            creditCount = inserted.count { it.type == TxType.INCOME },
            skippedDuplicates = parsed.size - inserted.size
        )
    }

    /**
     * Syncs SMS inbox (only used in smsSync build flavor where READ_SMS is declared).
     */
    suspend fun syncSmsInbox(): SyncResult = withContext(ioDispatcher) {
        val report = syncSmsInboxDetailed()
        SyncResult(
            scannedCount = report.scannedCount,
            parsedCount = report.parsedCount,
            insertedCount = report.insertedCount,
            skippedDuplicates = report.skippedDuplicates
        )
    }

    suspend fun exportCsvShareUri(): Uri = withContext(ioDispatcher) {
        val all = database.txDao().getAllOnce().map { it.toDomain() }
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ENGLISH)
        val csv = buildString {
            append('\uFEFF')
            appendLine("Date,Type,Title,Category,Amount,Currency,Payment Method,Note")
            all.forEach { tx ->
                val dateStr = Instant.ofEpochMilli(tx.timestampMillis)
                    .atZone(ZoneId.of("Asia/Kolkata"))
                    .format(fmt)
                val row = listOf(
                    dateStr,
                    tx.type.label,
                    tx.title,
                    tx.category.displayName,
                    String.format(Locale.US, "%.2f", tx.amount),
                    tx.currency,
                    tx.paymentMethod.label,
                    tx.note
                )
                appendLine(row.joinToString(",") { escapeCsv(it) })
            }
        }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "Kharcha_Export_${System.currentTimeMillis()}.csv")
        file.writeText(csv, Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        val safe = if (clean.isNotEmpty() && clean[0] in listOf('=', '+', '-', '@', '\t')) "'$clean" else clean
        return if (safe.contains(',') || safe.contains('"')) "\"${safe.replace("\"", "\"\"")}\"" else safe
    }

    private fun com.rupeeledger.app.domain.model.Transaction.toKharchaEntity(): KharchaTxEntity {
        val khType = if (type == TransactionType.CREDIT) TxType.INCOME else TxType.EXPENSE
        val khCategory = when (category) {
            TransactionCategory.FOOD, TransactionCategory.GROCERIES -> KharchaCategory.FOOD
            TransactionCategory.TRAVEL -> KharchaCategory.TRANSPORT
            TransactionCategory.SHOPPING -> KharchaCategory.SHOPPING
            TransactionCategory.BILLS, TransactionCategory.INVESTMENT -> KharchaCategory.BILLS
            TransactionCategory.ENTERTAINMENT -> KharchaCategory.ENTERTAINMENT
            TransactionCategory.HEALTH -> KharchaCategory.HEALTH
            TransactionCategory.SALARY -> KharchaCategory.SALARY
            TransactionCategory.REFUND, TransactionCategory.CASHBACK -> KharchaCategory.REFUND
            else -> if (khType == TxType.INCOME) KharchaCategory.FREELANCE else KharchaCategory.BILLS
        }
        val khMethod = when (paymentMode) {
            PaymentMode.UPI -> KharchaPaymentMethod.UPI
            PaymentMode.CREDIT_CARD -> KharchaPaymentMethod.CREDIT_CARD
            PaymentMode.DEBIT_CARD -> KharchaPaymentMethod.CARD
            PaymentMode.BANK_ACCOUNT -> KharchaPaymentMethod.NETBANKING
            PaymentMode.MANUAL_CASH -> KharchaPaymentMethod.CASH
        }
        val noteParts = buildList {
            if (!bankName.isNullOrBlank()) {
                val acctLabel = if (!accountLast4.isNullOrBlank()) "$bankName XX$accountLast4" else bankName
                add(acctLabel)
            } else if (!accountLast4.isNullOrBlank()) {
                add("A/c XX$accountLast4")
            }
            if (!upiId.isNullOrBlank()) add(upiId)
            if (!referenceId.isNullOrBlank()) add("Ref: $referenceId")
        }
        return KharchaTxEntity(
            id = "sms_${UUID.randomUUID()}",
            type = khType.id,
            title = merchant.ifBlank { khCategory.displayName },
            categoryId = khCategory.id,
            amount = amount,
            currency = "INR",
            paymentMethod = khMethod.id,
            timestampMillis = timestampMillis,
            note = noteParts.joinToString(" · "),
            smsHash = smsHash
        )
    }

    private fun KharchaTxEntity.toDomain() = KharchaTransaction(
        id = id,
        type = TxType.fromId(type),
        title = title,
        categoryId = categoryId,
        amount = amount,
        currency = currency,
        paymentMethod = KharchaPaymentMethod.fromId(paymentMethod),
        timestampMillis = timestampMillis,
        note = note,
        receiptUri = receiptUri,
        recurringId = recurringId,
        smsHash = smsHash
    )

    private fun KharchaTransaction.toEntity() = KharchaTxEntity(
        id = id,
        type = type.id,
        title = title,
        categoryId = categoryId,
        amount = amount,
        currency = currency,
        paymentMethod = paymentMethod.id,
        timestampMillis = timestampMillis,
        note = note,
        receiptUri = receiptUri,
        recurringId = recurringId,
        smsHash = smsHash
    )

    private fun KharchaBudgetEntity.toDomain() = KharchaBudget(
        id = id, categoryId = categoryId, month = month, limit = limitAmount
    )

    private fun KharchaBudget.toEntity() = KharchaBudgetEntity(
        id = id, categoryId = categoryId, month = month, limitAmount = limit
    )

    private fun KharchaMonthHistoryEntity.toDomain() = MonthSummary(
        month = month, income = income, expenses = expenses, note = note, spentByDay22 = spentByDay22
    )

    private fun KharchaRecurringEntity.toDomain() = RecurringItem(
        id = id,
        title = title,
        categoryId = categoryId,
        amount = amount,
        dayOfMonth = dayOfMonth,
        type = TxType.fromId(type)
    )

    private fun RecurringItem.toEntity() = KharchaRecurringEntity(
        id = id,
        title = title,
        categoryId = categoryId,
        amount = amount,
        dayOfMonth = dayOfMonth,
        type = type.id
    )
}
