package com.karta.budget.data.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.local.entity.WishlistEntity
import com.karta.budget.domain.worker.ReminderScheduler
import com.karta.budget.ui.settings.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles the "Skip" notification action from 24h Impulse Hold reminders.
 */
class ImpulseNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_SKIP_IMPULSE_ITEM) return
        val itemId = intent.getStringExtra(EXTRA_ITEM_ID) ?: return
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)

        if (notificationId != -1) {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(appContext).wishlistDao()
                val existing = dao.getById(itemId)
                if (existing != null && !existing.isDeleted && existing.status == WishlistEntity.STATUS_COOLING) {
                    dao.upsert(
                        existing.copy(
                            status = WishlistEntity.STATUS_SKIPPED,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    UserPreferencesRepository(appContext).markPendingSync()
                    ReminderScheduler.cancelImpulseReminder(appContext, itemId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SKIP_IMPULSE_ITEM = "com.karta.budget.ACTION_SKIP_IMPULSE_ITEM"
        const val EXTRA_ITEM_ID = "extra_impulse_item_id"
        const val EXTRA_NOTIFICATION_ID = "extra_impulse_notification_id"
    }
}
