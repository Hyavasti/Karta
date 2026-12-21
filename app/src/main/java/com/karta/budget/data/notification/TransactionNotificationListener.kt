package com.karta.budget.data.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.karta.budget.MainActivity
import com.karta.budget.ui.settings.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Strictly opt-in, 100% on-device NotificationListenerService that detects GCash, Maya,
 * and GoTyme outgoing payment alerts and posts a quiet local draft notification.
 */
class TransactionNotificationListener : NotificationListenerService() {

    private val listenerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val packageName = sbn.packageName ?: return
        if (!WalletNotificationParser.isSupportedPackage(packageName)) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val text = bigText ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()

        val draft = WalletNotificationParser.parse(
            packageName = packageName,
            title = title,
            body = text
        ) ?: return

        listenerScope.launch {
            val prefs = UserPreferencesRepository(applicationContext).preferencesFlow.first()
            if (!prefs.smartCaptureEnabled) return@launch
            if (!hasNotificationPermission(applicationContext)) return@launch

            ensureNotificationChannel(applicationContext)
            val formattedAmount = prefs.currency.format(draft.amount)
            val contentTitle = "Log $formattedAmount from ${draft.provider}?"
            val contentText = if (!draft.merchantName.isNullOrBlank()) {
                "Paid to ${draft.merchantName}. Tap to review and save."
            } else {
                "Tap to review and save."
            }

            val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_DRAFT_AMOUNT, draft.amount)
                putExtra(EXTRA_DRAFT_NOTE, draft.merchantName ?: draft.provider)
                putExtra(EXTRA_DRAFT_PROVIDER, draft.provider)
            }
            val requestCode = (System.currentTimeMillis() and 0x7FFF).toInt()
            val pendingIntent = PendingIntent.getActivity(
                applicationContext,
                requestCode,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(contentTitle)
                .setContentText(contentText)
                .setPriority(NotificationCompat.PRIORITY_LOW)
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
                NotificationManagerCompat.from(applicationContext).notify(
                    NOTIFICATION_ID_OFFSET + requestCode,
                    notification
                )
            }
        }
    }

    override fun onDestroy() {
        listenerScope.cancel()
        super.onDestroy()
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
                "Smart Expense Drafts",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Quiet local prompts for detected GCash, Maya, and GoTyme payments."
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "karta_smart_capture"
        const val EXTRA_DRAFT_AMOUNT = "extra_draft_amount"
        const val EXTRA_DRAFT_NOTE = "extra_draft_note"
        const val EXTRA_DRAFT_PROVIDER = "extra_draft_provider"
        private const val NOTIFICATION_ID_OFFSET = 40_000
    }
}
