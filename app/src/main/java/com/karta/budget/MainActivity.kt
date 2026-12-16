package com.karta.budget

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.CashRepository
import com.karta.budget.data.repository.ExpenseRepository
import com.karta.budget.data.repository.SubscriptionRepository
import com.karta.budget.data.repository.CloudSyncRepository
import com.karta.budget.domain.worker.CloudSyncWorker
import com.karta.budget.domain.worker.ReminderScheduler
import com.karta.budget.ui.navigation.KartaNavHost
import com.karta.budget.ui.settings.ThemeMode
import com.karta.budget.ui.settings.UserPreferences
import com.karta.budget.ui.settings.UserPreferencesRepository
import com.karta.budget.ui.theme.KartaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ReminderScheduler.ensureDailyReminderSchedule(applicationContext)
        CloudSyncWorker.ensurePeriodicSyncSchedule(applicationContext)

        val database = AppDatabase.getInstance(applicationContext)
        val expenseRepository = ExpenseRepository(database.expenseDao())
        val cardRepository = CardRepository(
            cardDao = database.cardDao(),
            expenseDao = database.expenseDao(),
            subscriptionDao = database.subscriptionDao()
        )
        val cashRepository = CashRepository(
            cashDao = database.cashDao(),
            expenseDao = database.expenseDao()
        )
        val subscriptionRepository = SubscriptionRepository(database.subscriptionDao())
        val preferencesRepository = UserPreferencesRepository(applicationContext)
        val cloudSyncRepository = CloudSyncRepository(database, preferencesRepository)

        setContent {
            val prefs by preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = UserPreferences())
            val systemDark = isSystemInDarkTheme()
            val isDark = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            KartaTheme(
                themeMode = prefs.themeMode,
                accentColor = prefs.accentColor,
                currency = prefs.currency
            ) {
                KartaNavHost(
                    expenseRepository = expenseRepository,
                    cashRepository = cashRepository,
                    cardRepository = cardRepository,
                    subscriptionRepository = subscriptionRepository,
                    preferencesRepository = preferencesRepository,
                    cloudSyncRepository = cloudSyncRepository,
                    username = prefs.username
                )
            }
        }
    }
}
