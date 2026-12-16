package com.karta.budget.domain.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.repository.CloudSyncRepository
import com.karta.budget.ui.settings.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Periodic background worker that backs up Karta's local Room snapshot to Neon
 * when network connectivity is available and cloud sync credentials are configured.
 */
class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val preferencesRepository = UserPreferencesRepository(applicationContext)
        val prefs = preferencesRepository.preferencesFlow.first()

        if (prefs.username.isBlank() || !prefs.syncPin.matches(Regex("^\\d{4,6}$"))) {
            return Result.success()
        }

        val syncRepository = CloudSyncRepository(
            database = AppDatabase.getInstance(applicationContext),
            preferencesRepository = preferencesRepository
        )

        val result = syncRepository.backupNow()
        return result.fold(
            onSuccess = { Result.success() },
            onFailure = { error ->
                if (error is IOException) Result.retry() else Result.failure()
            }
        )
    }

    companion object {
        private const val UNIQUE_SYNC_WORK = "karta_cloud_sync_periodic"

        fun ensurePeriodicSyncSchedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<CloudSyncWorker>(
                12,
                TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_SYNC_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
