package com.karta.budget.domain.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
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
 * Background worker that pushes Karta's local Room snapshot to the remote sync API
 * when network connectivity is available and an active session exists.
 */
class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val preferencesRepository = UserPreferencesRepository(applicationContext)
        val prefs = preferencesRepository.preferencesFlow.first()

        if (!prefs.isSignedIn) {
            return Result.success()
        }

        val syncRepository = CloudSyncRepository(
            context = applicationContext,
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
        private const val ONE_TIME_SYNC_WORK = "karta_cloud_sync_one_time"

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

        fun enqueueOneTimeSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<CloudSyncWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                ONE_TIME_SYNC_WORK,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancelAllSyncWork(context: Context) {
            val workManager = WorkManager.getInstance(context.applicationContext)
            workManager.cancelUniqueWork(UNIQUE_SYNC_WORK)
            workManager.cancelUniqueWork(ONE_TIME_SYNC_WORK)
        }
    }
}
