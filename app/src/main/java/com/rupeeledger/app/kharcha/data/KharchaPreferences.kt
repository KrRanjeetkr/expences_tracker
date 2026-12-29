package com.rupeeledger.app.kharcha.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rupeeledger.app.kharcha.model.KharchaSettings
import com.rupeeledger.app.kharcha.model.StatsChartType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.kharchaDataStore: DataStore<Preferences> by preferencesDataStore(name = "kharcha_prefs")

@Singleton
class KharchaPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val settings: Flow<KharchaSettings> = context.kharchaDataStore.data.map { p ->
        KharchaSettings(
            userName = p[KEY_USER_NAME] ?: "Aarav Sharma",
            userEmail = p[KEY_USER_EMAIL] ?: "aarav.sharma@email.com",
            currency = "INR",
            monthlyBudget = p[KEY_MONTHLY_BUDGET] ?: 60_000.0,
            dailyReminder = p[KEY_DAILY_REMINDER] ?: true,
            weeklySummary = p[KEY_WEEKLY_SUMMARY] ?: true,
            monthlySummary = p[KEY_MONTHLY_SUMMARY] ?: true,
            smsPromptDismissed = p[KEY_SMS_PROMPT_DISMISSED] ?: false,
            reminderTime = p[KEY_REMINDER_TIME] ?: "21:00",
            darkMode = false,
            appLock = p[KEY_APP_LOCK] ?: false,
            statsChartType = StatsChartType.fromId(p[KEY_STATS_CHART_TYPE]),
            hasOnboarded = p[KEY_HAS_ONBOARDED] ?: false,
            seedLoaded = p[KEY_SEED_LOADED] ?: false,
            hasUnreadNotification = p[KEY_UNREAD_NOTIF] ?: true,
            googleEmail = p[KEY_GOOGLE_EMAIL] ?: "",
            skippedSignIn = p[KEY_SKIPPED_SIGN_IN] ?: false,
            lastBackupAt = p[KEY_LAST_BACKUP_AT] ?: 0L,
            backupError = p[KEY_BACKUP_ERROR] ?: "",
            spendAlert = p[KEY_SPEND_ALERT] ?: true,
            spendAlertPercent = p[KEY_SPEND_ALERT_PERCENT] ?: 70
        )
    }

    suspend fun setSpendAlert(enabled: Boolean) {
        context.kharchaDataStore.edit { it[KEY_SPEND_ALERT] = enabled }
    }

    suspend fun setSpendAlertPercent(percent: Int) {
        context.kharchaDataStore.edit { it[KEY_SPEND_ALERT_PERCENT] = percent.coerceIn(10, 100) }
    }

    suspend fun setGoogleAccount(email: String) {
        context.kharchaDataStore.edit { it[KEY_GOOGLE_EMAIL] = email }
    }

    suspend fun setSkippedSignIn(value: Boolean) {
        context.kharchaDataStore.edit { it[KEY_SKIPPED_SIGN_IN] = value }
    }

    suspend fun setBackupResult(atMillis: Long?, error: String) {
        context.kharchaDataStore.edit {
            if (atMillis != null) it[KEY_LAST_BACKUP_AT] = atMillis
            it[KEY_BACKUP_ERROR] = error
        }
    }

    /** Everything kept here, as plain values, for the Drive backup file. */
    suspend fun snapshotForBackup(): Map<String, Any> {
        val p = context.kharchaDataStore.data.first()
        return buildMap {
            p[KEY_USER_NAME]?.let { put("userName", it) }
            p[KEY_MONTHLY_BUDGET]?.let { put("monthlyBudget", it) }
            p[KEY_DAILY_REMINDER]?.let { put("dailyReminder", it) }
            p[KEY_WEEKLY_SUMMARY]?.let { put("weeklySummary", it) }
            p[KEY_MONTHLY_SUMMARY]?.let { put("monthlySummary", it) }
            p[KEY_REMINDER_TIME]?.let { put("reminderTime", it) }
            p[KEY_APP_LOCK]?.let { put("appLock", it) }
            p[KEY_STATS_CHART_TYPE]?.let { put("statsChartType", it) }
            p[KEY_SPEND_ALERT]?.let { put("spendAlert", it) }
            p[KEY_SPEND_ALERT_PERCENT]?.let { put("spendAlertPercent", it) }
            put("ignoredSms", p[KEY_IGNORED_SMS] ?: emptySet<String>())
            put("recurringDone", p[KEY_RECURRING_DONE] ?: emptySet<String>())
            put("budgetCarried", p[KEY_BUDGET_CARRIED] ?: emptySet<String>())
        }
    }

    /** Restores what [snapshotForBackup] wrote; the account itself is set separately. */
    @Suppress("UNCHECKED_CAST")
    suspend fun restoreFromBackup(values: Map<String, Any?>) {
        context.kharchaDataStore.edit { p ->
            (values["userName"] as? String)?.let { p[KEY_USER_NAME] = it }
            (values["monthlyBudget"] as? Double)?.let { p[KEY_MONTHLY_BUDGET] = it }
            (values["dailyReminder"] as? Boolean)?.let { p[KEY_DAILY_REMINDER] = it }
            (values["weeklySummary"] as? Boolean)?.let { p[KEY_WEEKLY_SUMMARY] = it }
            (values["monthlySummary"] as? Boolean)?.let { p[KEY_MONTHLY_SUMMARY] = it }
            (values["reminderTime"] as? String)?.let { p[KEY_REMINDER_TIME] = it }
            (values["appLock"] as? Boolean)?.let { p[KEY_APP_LOCK] = it }
            (values["statsChartType"] as? String)?.let { p[KEY_STATS_CHART_TYPE] = it }
            (values["spendAlert"] as? Boolean)?.let { p[KEY_SPEND_ALERT] = it }
            (values["spendAlertPercent"] as? Number)?.let { p[KEY_SPEND_ALERT_PERCENT] = it.toInt() }
            (values["ignoredSms"] as? Set<String>)?.let { p[KEY_IGNORED_SMS] = it }
            (values["recurringDone"] as? Set<String>)?.let { p[KEY_RECURRING_DONE] = it }
            (values["budgetCarried"] as? Set<String>)?.let { p[KEY_BUDGET_CARRIED] = it }
            p[KEY_HAS_ONBOARDED] = true
        }
    }

    suspend fun setHasOnboarded(value: Boolean) {
        context.kharchaDataStore.edit { it[KEY_HAS_ONBOARDED] = value }
    }

    suspend fun setSeedLoaded(value: Boolean) {
        context.kharchaDataStore.edit { it[KEY_SEED_LOADED] = value }
    }

    suspend fun updateProfile(name: String, email: String) {
        context.kharchaDataStore.edit {
            it[KEY_USER_NAME] = name.trim().ifBlank { "Aarav Sharma" }
            it[KEY_USER_EMAIL] = email.trim().ifBlank { "aarav.sharma@email.com" }
        }
    }

    suspend fun setMonthlyBudget(limit: Double) {
        context.kharchaDataStore.edit { it[KEY_MONTHLY_BUDGET] = limit.coerceAtLeast(0.0) }
    }

    suspend fun setDailyReminder(enabled: Boolean) {
        context.kharchaDataStore.edit { it[KEY_DAILY_REMINDER] = enabled }
    }

    suspend fun setWeeklySummary(enabled: Boolean) {
        context.kharchaDataStore.edit { it[KEY_WEEKLY_SUMMARY] = enabled }
    }

    suspend fun setMonthlySummary(enabled: Boolean) {
        context.kharchaDataStore.edit { it[KEY_MONTHLY_SUMMARY] = enabled }
    }

    suspend fun setSmsPromptDismissed() {
        context.kharchaDataStore.edit { it[KEY_SMS_PROMPT_DISMISSED] = true }
    }

    suspend fun setAppLock(enabled: Boolean) {
        context.kharchaDataStore.edit { it[KEY_APP_LOCK] = enabled }
    }

    suspend fun setStatsChartType(type: StatsChartType) {
        context.kharchaDataStore.edit { it[KEY_STATS_CHART_TYPE] = type.id }
    }

    suspend fun setUnreadNotification(unread: Boolean) {
        context.kharchaDataStore.edit { it[KEY_UNREAD_NOTIF] = unread }
    }

    /** SMS the user skipped or deleted; a later sync must not offer them again. */
    suspend fun ignoredSmsHashes(): Set<String> =
        context.kharchaDataStore.data.map { it[KEY_IGNORED_SMS] ?: emptySet() }.first()

    suspend fun ignoreSmsHashes(hashes: Collection<String>) {
        if (hashes.isEmpty()) return
        context.kharchaDataStore.edit { it[KEY_IGNORED_SMS] = (it[KEY_IGNORED_SMS] ?: emptySet()) + hashes }
    }

    /** Occurrences of recurring payments already added (or deleted by the user): never re-add. */
    suspend fun recurringDoneKeys(): Set<String> =
        context.kharchaDataStore.data.map { it[KEY_RECURRING_DONE] ?: emptySet() }.first()

    suspend fun markRecurringDone(keys: Collection<String>) {
        if (keys.isEmpty()) return
        context.kharchaDataStore.edit { it[KEY_RECURRING_DONE] = (it[KEY_RECURRING_DONE] ?: emptySet()) + keys }
    }

    /** Months whose budgets were already carried forward; never carry into the same month twice. */
    suspend fun budgetCarriedMonths(): Set<String> =
        context.kharchaDataStore.data.map { it[KEY_BUDGET_CARRIED] ?: emptySet() }.first()

    suspend fun markBudgetCarried(month: String) {
        context.kharchaDataStore.edit { it[KEY_BUDGET_CARRIED] = (it[KEY_BUDGET_CARRIED] ?: emptySet()) + month }
    }

    suspend fun resetAll(keepSeedFlag: Boolean = false) {
        context.kharchaDataStore.edit {
            val account = it[KEY_GOOGLE_EMAIL]
            it.clear()
            if (keepSeedFlag) it[KEY_SEED_LOADED] = true
            if (account != null) it[KEY_GOOGLE_EMAIL] = account
        }
    }

    private companion object {
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        val KEY_MONTHLY_BUDGET = doublePreferencesKey("monthly_budget")
        val KEY_DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
        val KEY_WEEKLY_SUMMARY = booleanPreferencesKey("weekly_summary")
        val KEY_MONTHLY_SUMMARY = booleanPreferencesKey("monthly_summary")
        val KEY_SMS_PROMPT_DISMISSED = booleanPreferencesKey("sms_prompt_dismissed")
        val KEY_REMINDER_TIME = stringPreferencesKey("reminder_time")
        val KEY_APP_LOCK = booleanPreferencesKey("app_lock")
        val KEY_STATS_CHART_TYPE = stringPreferencesKey("stats_chart_type")
        val KEY_HAS_ONBOARDED = booleanPreferencesKey("has_onboarded")
        val KEY_SEED_LOADED = booleanPreferencesKey("seed_loaded")
        val KEY_UNREAD_NOTIF = booleanPreferencesKey("unread_notif")
        val KEY_IGNORED_SMS = stringSetPreferencesKey("ignored_sms_hashes")
        val KEY_RECURRING_DONE = stringSetPreferencesKey("recurring_done")
        val KEY_BUDGET_CARRIED = stringSetPreferencesKey("budget_carried_months")
        val KEY_GOOGLE_EMAIL = stringPreferencesKey("google_email")
        val KEY_SKIPPED_SIGN_IN = booleanPreferencesKey("skipped_sign_in")
        val KEY_SPEND_ALERT = booleanPreferencesKey("spend_alert")
        val KEY_SPEND_ALERT_PERCENT = androidx.datastore.preferences.core.intPreferencesKey("spend_alert_percent")
        val KEY_LAST_BACKUP_AT = androidx.datastore.preferences.core.longPreferencesKey("last_backup_at")
        val KEY_BACKUP_ERROR = stringPreferencesKey("backup_error")
    }
}
