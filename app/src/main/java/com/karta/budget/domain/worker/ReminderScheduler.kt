package com.karta.budget.domain.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Schedules local-only WorkManager checks for upcoming subscription renewals.
 */
object ReminderScheduler {

    private const val PERIODIC_WORK_NAME = "karta_daily_subscription_reminders"
    private const val IMMEDIATE_WORK_NAME = "karta_immediate_subscription_check"

    fun ensureDailyReminderSchedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<SubscriptionReminderWorker>(
            24L,
            TimeUnit.HOURS
        ).build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun triggerImmediateCheck(context: Context) {
        val request = OneTimeWorkRequestBuilder<SubscriptionReminderWorker>().build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelAllReminders(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
        workManager.cancelUniqueWork(IMMEDIATE_WORK_NAME)
    }
}
