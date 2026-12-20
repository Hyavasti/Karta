package com.karta.budget.data.worker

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
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.min

/**
 * Checks local Room card records and posts local notifications 3 days before a card's due day.
 */
class CardDueReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        ensureNotificationChannel(applicationContext)

        val database = AppDatabase.getInstance(applicationContext)
        val cards = database.cardDao().observeAllCards().first()
        val today = LocalDate.now()
        val dateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
        val notificationManager = NotificationManagerCompat.from(applicationContext)

        cards.forEach { card ->
            if (card.isDebit) return@forEach
            val dueDay = card.dueDay ?: return@forEach
            if (dueDay !in 1..31) return@forEach

            val clampedThisMonth = min(dueDay, today.lengthOfMonth())
            val nextDueDate = if (today.dayOfMonth <= clampedThisMonth) {
                today.withDayOfMonth(clampedThisMonth)
            } else {
                val nextMonth = today.plusMonths(1)
                nextMonth.withDayOfMonth(min(dueDay, nextMonth.lengthOfMonth()))
            }

            val daysUntilDue = ChronoUnit.DAYS.between(today, nextDueDate)
            if (daysUntilDue !in 0L..3L) return@forEach

            val formattedDue = nextDueDate.format(dateFormatter)
            val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                applicationContext,
                NOTIFICATION_ID_OFFSET + card.id.toInt(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val whenText = when (daysUntilDue) {
                0L -> "Due today ($formattedDue)"
                1L -> "Due tomorrow ($formattedDue)"
                else -> "Due in $daysUntilDue days ($formattedDue)"
            }

            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("Card payment due: ${card.cardName}")
                .setContentText("•••• ${card.lastFourDigits} · $whenText")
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
                    NOTIFICATION_ID_OFFSET + card.id.toInt(),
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
                "Card Due Dates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Local reminders 3 days before card statement due dates."
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "karta_card_due_reminders"
        private const val NOTIFICATION_ID_OFFSET = 20_000
    }
}
