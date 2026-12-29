package com.rupeeledger.app.kharcha.backup

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.android.gms.common.api.ApiException
import com.rupeeledger.app.kharcha.data.KharchaPreferences
import com.rupeeledger.app.kharcha.data.KharchaRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local database first, Google Drive second: every change is saved to kharcha.db straight away,
 * and a copy goes to the signed-in user's Drive shortly after (and once a day), when online.
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: KharchaRepository,
    private val preferences: KharchaPreferences
) {
    enum class Outcome { DONE, NOTHING_TO_BACK_UP, NEEDS_SIGN_IN, RETRY_LATER }

    private val mutex = Mutex()

    suspend fun backUpNow(): Outcome = mutex.withLock {
        val email = preferences.settings.first().googleEmail
        if (email.isBlank()) return Outcome.NEEDS_SIGN_IN
        // Never overwrite a good Drive copy with an empty phone (fresh install, or after Reset).
        if (repository.hasNoUserData()) return Outcome.NOTHING_TO_BACK_UP
        try {
            val auth = GoogleAuth.authorize(context, email)
            val token = auth.accessToken
            if (auth.hasResolution() || token == null) {
                preferences.setBackupResult(null, "Google needs you to sign in again to keep backing up.")
                return Outcome.NEEDS_SIGN_IN
            }
            DriveBackup.upload(token, repository.exportBackupJson())
            preferences.setBackupResult(System.currentTimeMillis(), "")
            Outcome.DONE
        } catch (e: ApiException) {
            preferences.setBackupResult(null, GoogleAuth.describe(e))
            Outcome.RETRY_LATER
        } catch (e: IOException) {
            preferences.setBackupResult(null, "Couldn't reach Google Drive. Will try again when you're online.")
            Outcome.RETRY_LATER
        }
    }

    companion object {
        private const val SOON = "kharcha_backup_soon"
        private const val DAILY = "kharcha_backup_daily"

        private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** Back up ~30s after the latest change; more changes in that window push it back. */
        fun requestSoon(context: Context) {
            val work = OneTimeWorkRequestBuilder<DriveBackupWorker>()
                .setInitialDelay(30, TimeUnit.SECONDS)
                .setConstraints(online)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(SOON, ExistingWorkPolicy.REPLACE, work)
        }

        fun scheduleDaily(context: Context) {
            val work = PeriodicWorkRequestBuilder<DriveBackupWorker>(1, TimeUnit.DAYS).setConstraints(online).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(DAILY, ExistingPeriodicWorkPolicy.KEEP, work)
        }

        fun cancelAll(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(SOON)
            WorkManager.getInstance(context).cancelUniqueWork(DAILY)
        }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BackupEntryPoint {
    fun backupManager(): BackupManager
}

class DriveBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val manager = EntryPointAccessors.fromApplication(applicationContext, BackupEntryPoint::class.java).backupManager()
        return when (manager.backUpNow()) {
            BackupManager.Outcome.RETRY_LATER -> if (runAttemptCount < 5) Result.retry() else Result.failure()
            else -> Result.success()
        }
    }
}
