package com.karta.budget.domain.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.karta.budget.MainActivity
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.ui.settings.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Checks local Room subscription records and posts local renewal notifications
 * without any network access or external telemetry.
 */
class SubscriptionReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        ensureNotificationChannel(applicationContext)

        val database = AppDatabase.getInstance(applicationContext)
        val dueSubscriptions = database.subscriptionDao()
            .getSubscriptionsDueForReminder(System.currentTimeMillis())

        val dateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
        val currency = UserPreferencesRepository(applicationContext).preferencesFlow.first().currency
        val notificationManager = NotificationManagerCompat.from(applicationContext)

        dueSubscriptions.forEach { subscription ->
            val dueDate = Instant.ofEpochMilli(subscription.nextBillingTimestamp)
                .atZone(ZoneId.systemDefault())
                .format(dateFormatter)
            val formattedAmount = currency.format(subscription.amount)

            val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                applicationContext,
                subscription.id.toInt(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("Upcoming renewal: ${subscription.serviceName}")
                .setContentText("$formattedAmount due on $dueDate")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            if (
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                notificationManager.notify(
                    NOTIFICATION_ID_OFFSET + subscription.id.toInt(),
                    notification
                )
            }
        }

        return Result.success()
    }

    private fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Subscription Renewals",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Local reminders before recurring subscription renewals."
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "karta_subscription_reminders"
        private const val NOTIFICATION_ID_OFFSET = 10_000
    }
}
