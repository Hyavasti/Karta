package com.karta.budget.domain.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.karta.budget.data.worker.CardDueReminderWorker
import com.karta.budget.data.worker.ImpulseReminderWorker
import java.util.concurrent.TimeUnit

/**
 * Schedules local-only WorkManager checks for upcoming subscription renewals and card due dates.
 */
object ReminderScheduler {

    private const val PERIODIC_WORK_NAME = "karta_daily_subscription_reminders"
    private const val IMMEDIATE_WORK_NAME = "karta_immediate_subscription_check"
    private const val CARD_DUE_PERIODIC_WORK_NAME = "karta_daily_card_due_reminders"

    fun ensureDailyReminderSchedule(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)

        val subscriptionRequest = PeriodicWorkRequestBuilder<SubscriptionReminderWorker>(
            24L,
            TimeUnit.HOURS
        ).build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            subscriptionRequest
        )

        val cardDueRequest = PeriodicWorkRequestBuilder<CardDueReminderWorker>(
            24L,
            TimeUnit.HOURS
        ).build()

        workManager.enqueueUniquePeriodicWork(
            CARD_DUE_PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            cardDueRequest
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

    fun scheduleImpulseReminder(
        context: Context,
        itemId: String,
        itemName: String,
        price: Double,
        delayMillis: Long
    ) {
        val request = OneTimeWorkRequestBuilder<ImpulseReminderWorker>()
            .setInitialDelay(delayMillis.coerceAtLeast(1_000L), TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    ImpulseReminderWorker.KEY_ITEM_ID to itemId,
                    ImpulseReminderWorker.KEY_ITEM_NAME to itemName,
                    ImpulseReminderWorker.KEY_PRICE to price
                )
            )
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "karta_impulse_$itemId",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelAllReminders(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
        workManager.cancelUniqueWork(IMMEDIATE_WORK_NAME)
        workManager.cancelUniqueWork(CARD_DUE_PERIODIC_WORK_NAME)
    }
}
