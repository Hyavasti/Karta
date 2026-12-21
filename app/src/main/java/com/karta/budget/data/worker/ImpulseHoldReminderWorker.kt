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
import com.karta.budget.data.local.entity.WishlistEntity
import com.karta.budget.data.notification.ImpulseNotificationReceiver
import com.karta.budget.ui.settings.UserPreferencesRepository
import kotlinx.coroutines.flow.first

/**
 * Fires at hour 24 of an impulse cooling hold with Skip and Review actions.
 */
class ImpulseHoldReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        val itemId = inputData.getString(KEY_ITEM_ID) ?: return Result.success()
        val itemName = inputData.getString(KEY_ITEM_NAME) ?: return Result.success()
        val price = inputData.getDouble(KEY_PRICE, 0.0)

        val item = AppDatabase.getInstance(applicationContext).wishlistDao().getById(itemId)
        if (item == null || item.isDeleted || item.status != WishlistEntity.STATUS_COOLING) {
            return Result.success()
        }

        ensureNotificationChannel(applicationContext)
        val currency = UserPreferencesRepository(applicationContext).preferencesFlow.first().currency
        val formattedPrice = currency.format(price)
        val notificationId = NOTIFICATION_ID_OFFSET + (itemId.hashCode() and 0x7FFF)

        val reviewIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_IMPULSE_HOLD, true)
        }
        val reviewPendingIntent = PendingIntent.getActivity(
            applicationContext,
            itemId.hashCode(),
            reviewIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val skipIntent = Intent(applicationContext, ImpulseNotificationReceiver::class.java).apply {
            action = ImpulseNotificationReceiver.ACTION_SKIP_IMPULSE_ITEM
            putExtra(ImpulseNotificationReceiver.EXTRA_ITEM_ID, itemId)
            putExtra(ImpulseNotificationReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val skipPendingIntent = PendingIntent.getBroadcast(
            applicationContext,
            (itemId.hashCode() xor 0x5A5A),
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("24 hours are up on $itemName ($formattedPrice)")
            .setContentText("Still want it, or keep the $formattedPrice?")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(reviewPendingIntent)
            .addAction(0, "Skip (+$formattedPrice saved)", skipPendingIntent)
            .addAction(0, "Review", reviewPendingIntent)
            .build()

        if (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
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
                "Impulse Cooling Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "24-hour cooling reminders before impulse purchases."
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "karta_impulse_reminders"
        const val KEY_ITEM_ID = "impulse_item_id"
        const val KEY_ITEM_NAME = "impulse_item_name"
        const val KEY_PRICE = "impulse_price"
        const val EXTRA_OPEN_IMPULSE_HOLD = "extra_open_impulse_hold"
        private const val NOTIFICATION_ID_OFFSET = 30_000
    }
}
