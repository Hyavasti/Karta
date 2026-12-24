package com.karta.budget

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.karta.budget.data.auth.BiometricAuthHelper
import com.karta.budget.data.local.AppDatabase
import com.karta.budget.data.notification.PendingNotificationDraft
import com.karta.budget.data.notification.TransactionNotificationListener
import com.karta.budget.data.worker.ImpulseHoldReminderWorker
import com.karta.budget.data.repository.AuthRepository
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.CashRepository
import com.karta.budget.data.repository.CloudSyncRepository
import com.karta.budget.data.repository.EWalletRepository
import com.karta.budget.data.repository.ExpenseRepository
import com.karta.budget.data.repository.SplitRepository
import com.karta.budget.data.repository.SubscriptionRepository
import com.karta.budget.data.repository.TransferRepository
import com.karta.budget.data.repository.WishlistRepository
import com.karta.budget.domain.worker.CloudSyncWorker
import com.karta.budget.domain.worker.ReminderScheduler
import com.karta.budget.ui.auth.AuthScreen
import com.karta.budget.ui.auth.AuthViewModel
import com.karta.budget.ui.navigation.KartaNavHost
import com.karta.budget.ui.onboarding.OnboardingScreen
import com.karta.budget.ui.onboarding.OnboardingViewModel
import com.karta.budget.ui.settings.ThemeMode
import com.karta.budget.ui.settings.UserPreferencesRepository
import com.karta.budget.ui.theme.KartaTheme

class MainActivity : FragmentActivity() {
    private val pendingNotificationDraftState = mutableStateOf<PendingNotificationDraft?>(null)
    private val openImpulseHoldSignalState = mutableStateOf(0)
    private val openAddExpenseSignalState = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingNotificationDraftState.value = extractNotificationDraft(intent)
        if (consumeOpenImpulseHoldExtra(intent)) {
            openImpulseHoldSignalState.value += 1
        }
        if (consumeOpenAddExpenseExtra(intent)) {
            openAddExpenseSignalState.value += 1
        }

        ReminderScheduler.ensureDailyReminderSchedule(applicationContext)
        CloudSyncWorker.ensurePeriodicSyncSchedule(applicationContext)

        val database = AppDatabase.getInstance(applicationContext)
        val preferencesRepository = UserPreferencesRepository(applicationContext)
        val cloudSyncRepository = CloudSyncRepository(applicationContext, database, preferencesRepository)
        val authRepository = AuthRepository(applicationContext, database, preferencesRepository, cloudSyncRepository)

        val expenseRepository = ExpenseRepository(
            expenseDao = database.expenseDao(),
            database = database,
            onLocalMutation = cloudSyncRepository::triggerAutoPush
        )
        val cardRepository = CardRepository(
            cardDao = database.cardDao(),
            expenseDao = database.expenseDao(),
            subscriptionDao = database.subscriptionDao(),
            database = database,
            onLocalMutation = cloudSyncRepository::triggerAutoPush
        )
        val cashRepository = CashRepository(
            cashDao = database.cashDao(),
            expenseDao = database.expenseDao(),
            transferDao = database.transferDao(),
            onLocalMutation = cloudSyncRepository::triggerAutoPush
        )
        val eWalletRepository = EWalletRepository(
            eWalletDao = database.eWalletDao(),
            expenseDao = database.expenseDao(),
            subscriptionDao = database.subscriptionDao(),
            database = database,
            onLocalMutation = cloudSyncRepository::triggerAutoPush
        )
        val subscriptionRepository = SubscriptionRepository(
            subscriptionDao = database.subscriptionDao(),
            onLocalMutation = cloudSyncRepository::triggerAutoPush
        )
        val transferRepository = TransferRepository(
            database = database,
            onLocalMutation = cloudSyncRepository::triggerAutoPush
        )
        val wishlistRepository = WishlistRepository(
            context = applicationContext,
            wishlistDao = database.wishlistDao(),
            onLocalMutation = cloudSyncRepository::triggerAutoPush
        )
        val splitRepository = SplitRepository(
            database = database,
            onLocalMutation = cloudSyncRepository::triggerAutoPush
        )

        setContent {
            val prefsOrNull by preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = null)
            val prefs = prefsOrNull
            val isDark = (prefs?.themeMode ?: ThemeMode.DARK) == ThemeMode.DARK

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

            var isAuthReady by remember { mutableStateOf(false) }
            var isUnlockedForSession by remember { mutableStateOf(false) }
            var isSigningInFromOnboarding by remember { mutableStateOf(false) }
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.provideFactory(authRepository)
            )

            val lifecycleOwner = LocalLifecycleOwner.current
            var isBiometricAvailable by remember {
                mutableStateOf(BiometricAuthHelper.isBiometricAvailable(this@MainActivity))
            }
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        isBiometricAvailable = BiometricAuthHelper.isBiometricAvailable(this@MainActivity)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(prefs, isBiometricAvailable) {
                if (prefs != null) {
                    authViewModel.syncRememberedUsername(prefs.rememberedUsername)
                    authViewModel.syncBiometricPreference(prefs.biometricEnabled)
                    authViewModel.syncBiometricAvailability(isBiometricAvailable)
                    if (!prefs.isSignedIn) {
                        isUnlockedForSession = false
                        authViewModel.resetToLogin()
                    }
                    isAuthReady = true
                }
            }

            if (!isAuthReady || prefs == null) {
                KartaTheme(themeMode = ThemeMode.DARK) {
                    KartaBootLoader()
                }
            } else {
                val canEnterApp = prefs.isSignedIn && isUnlockedForSession

                KartaTheme(
                    themeMode = prefs.themeMode,
                    accentColor = prefs.accentColor,
                    currency = prefs.currency
                ) {
                    if (!canEnterApp || isSigningInFromOnboarding) {
                        val authState by authViewModel.uiState.collectAsStateWithLifecycle()

                        AuthScreen(
                            state = authState,
                            isBiometricAvailable = isBiometricAvailable,
                            onModeSelected = authViewModel::selectMode,
                            onUsernameChange = authViewModel::onUsernameChange,
                            onPinChange = authViewModel::onPinChange,
                            onPinDigitClick = { digit ->
                                authViewModel.appendPinDigit(digit) {
                                    isUnlockedForSession = true
                                    isSigningInFromOnboarding = false
                                }
                            },
                            onPinBackspaceClick = authViewModel::backspacePin,
                            onConfirmPinChange = authViewModel::onConfirmPinChange,
                            onTogglePinVisibility = authViewModel::togglePinVisibility,
                            onToggleConfirmPinVisibility = authViewModel::toggleConfirmPinVisibility,
                            onRememberMeChange = authViewModel::onRememberMeChange,
                            onBiometricsClick = {
                                if (BiometricAuthHelper.isBiometricAvailable(this@MainActivity)) {
                                    BiometricAuthHelper.authenticate(
                                        activity = this@MainActivity,
                                        onSuccess = {
                                            authViewModel.unlockWithBiometrics {
                                                isUnlockedForSession = true
                                                isSigningInFromOnboarding = false
                                            }
                                        },
                                        onFallbackToPin = {
                                            authViewModel.openPinPad()
                                        },
                                        onError = { errorMsg ->
                                            authViewModel.openPinPad(notice = errorMsg)
                                        }
                                    )
                                } else {
                                    authViewModel.openPinPad(
                                        notice = "Fingerprint is unavailable or not enrolled. Enter your PIN."
                                    )
                                }
                            },
                            onPinLoginClick = {
                                authViewModel.openPinPad()
                            },
                            onSwitchAccount = authViewModel::switchToFullLogin,
                            onSubmit = {
                                authViewModel.submit(
                                    onAuthenticated = {
                                        isUnlockedForSession = true
                                        isSigningInFromOnboarding = false
                                    }
                                )
                            }
                        )
                    } else if (!prefs.hasCompletedOnboarding) {
                        val onboardingViewModel: OnboardingViewModel = viewModel(
                            factory = OnboardingViewModel.provideFactory(
                                preferencesRepository = preferencesRepository,
                                cashRepository = cashRepository,
                                eWalletRepository = eWalletRepository
                            )
                        )
                        OnboardingScreen(
                            viewModel = onboardingViewModel,
                            isSignedIn = prefs.isSignedIn,
                            signedInUsername = prefs.effectiveDisplayName,
                            isReplayMode = false,
                            onCompleted = {},
                            onSignInClick = {
                                onboardingViewModel.completeOnboarding {
                                    isSigningInFromOnboarding = true
                                }
                            }
                        )
                    } else {
                        KartaNavHost(
                            expenseRepository = expenseRepository,
                            cashRepository = cashRepository,
                            eWalletRepository = eWalletRepository,
                            cardRepository = cardRepository,
                            subscriptionRepository = subscriptionRepository,
                            transferRepository = transferRepository,
                            wishlistRepository = wishlistRepository,
                            splitRepository = splitRepository,
                            preferencesRepository = preferencesRepository,
                            cloudSyncRepository = cloudSyncRepository,
                            authRepository = authRepository,
                            username = prefs.effectiveDisplayName,
                            isSignedIn = prefs.isSignedIn,
                            pendingNotificationDraft = pendingNotificationDraftState.value,
                            onConsumeNotificationDraft = { pendingNotificationDraftState.value = null },
                            openImpulseHoldSignal = openImpulseHoldSignalState.value,
                            onConsumeImpulseHoldSignal = { openImpulseHoldSignalState.value = 0 },
                            openAddExpenseSignal = openAddExpenseSignalState.value,
                            onConsumeAddExpenseSignal = { openAddExpenseSignalState.value = 0 }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationDraft(intent)?.let { draft ->
            pendingNotificationDraftState.value = draft
        }
        if (consumeOpenImpulseHoldExtra(intent)) {
            openImpulseHoldSignalState.value += 1
        }
        if (consumeOpenAddExpenseExtra(intent)) {
            openAddExpenseSignalState.value += 1
        }
    }

    private fun consumeOpenAddExpenseExtra(intent: Intent?): Boolean {
        if (intent == null) return false
        val shouldOpen = intent.getBooleanExtra(EXTRA_OPEN_ADD_EXPENSE, false)
        if (shouldOpen) {
            intent.removeExtra(EXTRA_OPEN_ADD_EXPENSE)
        }
        return shouldOpen
    }

    private fun consumeOpenImpulseHoldExtra(intent: Intent?): Boolean {
        if (intent == null) return false
        val shouldOpen = intent.getBooleanExtra(ImpulseHoldReminderWorker.EXTRA_OPEN_IMPULSE_HOLD, false)
        if (shouldOpen) {
            intent.removeExtra(ImpulseHoldReminderWorker.EXTRA_OPEN_IMPULSE_HOLD)
        }
        return shouldOpen
    }

    private fun extractNotificationDraft(intent: Intent?): PendingNotificationDraft? {
        if (intent == null) return null
        val rawAmount = intent.extras?.get(TransactionNotificationListener.EXTRA_DRAFT_AMOUNT)
        val amount = (rawAmount as? Number)?.toDouble() ?: return null
        if (amount < 1.0) return null
        val note = intent.getStringExtra(TransactionNotificationListener.EXTRA_DRAFT_NOTE)
        val provider = intent.getStringExtra(TransactionNotificationListener.EXTRA_DRAFT_PROVIDER) ?: return null
        intent.removeExtra(TransactionNotificationListener.EXTRA_DRAFT_AMOUNT)
        intent.removeExtra(TransactionNotificationListener.EXTRA_DRAFT_NOTE)
        intent.removeExtra(TransactionNotificationListener.EXTRA_DRAFT_PROVIDER)
        return PendingNotificationDraft(
            amount = amount,
            note = note,
            provider = provider
        )
    }

    private companion object {
        const val EXTRA_OPEN_ADD_EXPENSE = "extra_open_add_expense"
    }
}

@Composable
private fun KartaBootLoader() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ComposeColor(0xFF0F1117)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.karta_icon),
                contentDescription = "Karta",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = ComposeColor(0xFF3B82F6),
                strokeWidth = 2.5.dp
            )
        }
    }
}
