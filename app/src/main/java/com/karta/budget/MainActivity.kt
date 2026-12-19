package com.karta.budget

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.repository.AuthRepository
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.CashRepository
import com.karta.budget.data.repository.CloudSyncRepository
import com.karta.budget.data.repository.ExpenseRepository
import com.karta.budget.data.repository.SubscriptionRepository
import com.karta.budget.domain.worker.CloudSyncWorker
import com.karta.budget.domain.worker.ReminderScheduler
import com.karta.budget.ui.auth.AuthScreen
import com.karta.budget.ui.auth.AuthViewModel
import com.karta.budget.ui.navigation.KartaNavHost
import com.karta.budget.ui.settings.ThemeMode
import com.karta.budget.ui.settings.UserPreferencesRepository
import com.karta.budget.ui.theme.KartaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ReminderScheduler.ensureDailyReminderSchedule(applicationContext)
        CloudSyncWorker.ensurePeriodicSyncSchedule(applicationContext)

        val database = AppDatabase.getInstance(applicationContext)
        val preferencesRepository = UserPreferencesRepository(applicationContext)
        val cloudSyncRepository = CloudSyncRepository(applicationContext, database, preferencesRepository)
        val authRepository = AuthRepository(applicationContext, database, preferencesRepository, cloudSyncRepository)

        val expenseRepository = ExpenseRepository(
            expenseDao = database.expenseDao(),
            onLocalMutation = cloudSyncRepository::triggerAutoPush
        )
        val cardRepository = CardRepository(
            cardDao = database.cardDao(),
            expenseDao = database.expenseDao(),
            subscriptionDao = database.subscriptionDao(),
            onLocalMutation = cloudSyncRepository::triggerAutoPush
        )
        val cashRepository = CashRepository(
            cashDao = database.cashDao(),
            expenseDao = database.expenseDao(),
            onLocalMutation = cloudSyncRepository::triggerAutoPush
        )
        val subscriptionRepository = SubscriptionRepository(
            subscriptionDao = database.subscriptionDao(),
            onLocalMutation = cloudSyncRepository::triggerAutoPush
        )

        setContent {
            val prefsOrNull by preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = null)
            val prefs = prefsOrNull
            val systemDark = isSystemInDarkTheme()
            val isDark = when (prefs?.themeMode ?: ThemeMode.DARK) {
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

            if (prefs == null) {
                KartaTheme {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                }
            } else {
                var isUnlockedForSession by remember { mutableStateOf(false) }
                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModel.provideFactory(authRepository)
                )

                LaunchedEffect(prefs.isSignedIn, prefs.rememberedUsername) {
                    authViewModel.syncRememberedUsername(prefs.rememberedUsername)
                    if (!prefs.isSignedIn) {
                        isUnlockedForSession = false
                        authViewModel.resetToLogin()
                    }
                }

                val canEnterApp = prefs.isSignedIn && isUnlockedForSession

                KartaTheme(
                    themeMode = prefs.themeMode,
                    accentColor = prefs.accentColor,
                    currency = prefs.currency
                ) {
                    if (!canEnterApp) {
                        val authState by authViewModel.uiState.collectAsStateWithLifecycle()

                        AuthScreen(
                            state = authState,
                            onModeSelected = authViewModel::selectMode,
                            onUsernameChange = authViewModel::onUsernameChange,
                            onPinChange = authViewModel::onPinChange,
                            onPinDigitClick = { digit ->
                                authViewModel.appendPinDigit(digit) {
                                    isUnlockedForSession = true
                                }
                            },
                            onPinBackspaceClick = authViewModel::backspacePin,
                            onConfirmPinChange = authViewModel::onConfirmPinChange,
                            onTogglePinVisibility = authViewModel::togglePinVisibility,
                            onToggleConfirmPinVisibility = authViewModel::toggleConfirmPinVisibility,
                            onRememberMeChange = authViewModel::onRememberMeChange,
                            onSwitchAccount = authViewModel::switchToFullLogin,
                            onSubmit = {
                                authViewModel.submit(
                                    onAuthenticated = { isUnlockedForSession = true }
                                )
                            }
                        )
                    } else {
                        KartaNavHost(
                            expenseRepository = expenseRepository,
                            cashRepository = cashRepository,
                            cardRepository = cardRepository,
                            subscriptionRepository = subscriptionRepository,
                            preferencesRepository = preferencesRepository,
                            cloudSyncRepository = cloudSyncRepository,
                            authRepository = authRepository,
                            username = prefs.effectiveDisplayName
                        )
                    }
                }
            }
        }
    }
}
