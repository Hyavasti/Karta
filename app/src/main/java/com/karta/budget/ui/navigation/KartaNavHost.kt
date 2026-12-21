package com.karta.budget.ui.navigation

import android.content.res.Configuration
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.karta.budget.data.auth.BiometricAuthHelper
import com.karta.budget.data.local.entity.WishlistEntity
import com.karta.budget.data.notification.PendingNotificationDraft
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
import com.karta.budget.ui.add_expense.AddExpenseBottomSheet
import com.karta.budget.ui.add_expense.AddExpenseViewModel
import com.karta.budget.ui.cards.CardDetailScreen
import com.karta.budget.ui.cards.CardsScreen
import com.karta.budget.ui.cards.CardsViewModel
import com.karta.budget.ui.cash.AddCashBottomSheet
import com.karta.budget.ui.cash.CashScreen
import com.karta.budget.ui.cash.CashViewModel
import com.karta.budget.ui.components.SyncingTopBanner
import com.karta.budget.ui.ewallet.AddEWalletSheet
import com.karta.budget.ui.ewallet.EWalletScreen
import com.karta.budget.ui.ewallet.EWalletViewModel
import com.karta.budget.ui.overview.ImpulsePaymentSelection
import com.karta.budget.ui.overview.OverviewScreen
import com.karta.budget.ui.overview.OverviewViewModel
import com.karta.budget.ui.settings.SettingsScreen
import com.karta.budget.ui.settings.SettingsViewModel
import com.karta.budget.ui.settings.UserPreferencesRepository
import com.karta.budget.ui.subscriptions.AddSubscriptionBottomSheet
import com.karta.budget.ui.subscriptions.AddSubscriptionViewModel
import com.karta.budget.ui.subscriptions.SubscriptionsScreen
import com.karta.budget.ui.subscriptions.SubscriptionsViewModel
import com.karta.budget.ui.theme.KartaHairlineBorderWidth

private const val CARD_DETAIL_ROUTE = "card_detail/{cardId}"

private data class PendingWishlistBuy(
    val item: WishlistEntity,
    val paymentSelection: ImpulsePaymentSelection?
)

private enum class KartaDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val shortLabel: String = label
) {
    OVERVIEW("overview", "Overview", Icons.Outlined.DonutLarge),
    CASH("cash", "Cash", Icons.Outlined.Payments),
    EWALLETS("ewallets", "E-Wallets", Icons.Outlined.AccountBalanceWallet),
    CARDS("cards", "Cards", Icons.Outlined.CreditCard),
    SUBSCRIPTIONS("subscriptions", "Subscriptions", Icons.Outlined.Autorenew, "Subs"),
    SETTINGS("settings", "Settings", Icons.Outlined.Settings)
}

@Composable
fun KartaNavHost(
    expenseRepository: ExpenseRepository,
    cashRepository: CashRepository,
    eWalletRepository: EWalletRepository,
    cardRepository: CardRepository,
    subscriptionRepository: SubscriptionRepository,
    transferRepository: TransferRepository,
    wishlistRepository: WishlistRepository,
    splitRepository: SplitRepository,
    preferencesRepository: UserPreferencesRepository,
    cloudSyncRepository: CloudSyncRepository,
    authRepository: AuthRepository,
    username: String,
    pendingNotificationDraft: PendingNotificationDraft? = null,
    onConsumeNotificationDraft: () -> Unit = {},
    openImpulseHoldSignal: Int = 0,
    onConsumeImpulseHoldSignal: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var showAddExpenseSheet by remember { mutableStateOf(false) }
    var pendingWishlistBuy by remember { mutableStateOf<PendingWishlistBuy?>(null) }
    var activeNotificationDraft by remember { mutableStateOf<PendingNotificationDraft?>(null) }

    LaunchedEffect(pendingNotificationDraft) {
        if (pendingNotificationDraft != null) {
            activeNotificationDraft = pendingNotificationDraft
            showAddExpenseSheet = true
            onConsumeNotificationDraft()
        }
    }
    LaunchedEffect(openImpulseHoldSignal) {
        if (openImpulseHoldSignal > 0 && currentRoute != KartaDestination.OVERVIEW.route) {
            navController.navigate(KartaDestination.OVERVIEW.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = false
                }
                launchSingleTop = true
            }
        }
    }
    var showAddCashSheet by remember { mutableStateOf(false) }
    var showAddEWalletSheet by remember { mutableStateOf(false) }
    var showAddSubscriptionSheet by remember { mutableStateOf(false) }
    var showAddCardDialog by remember { mutableStateOf(false) }

    val showChrome = currentRoute != CARD_DETAIL_ROUTE
    val showFab = currentRoute == KartaDestination.OVERVIEW.route ||
        currentRoute == KartaDestination.CASH.route ||
        currentRoute == KartaDestination.EWALLETS.route ||
        currentRoute == KartaDestination.CARDS.route ||
        currentRoute == KartaDestination.SUBSCRIPTIONS.route

    val configuration = LocalConfiguration.current
    val isBackgroundSyncing by cloudSyncRepository.isBackgroundPulling.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenWidth = maxWidth
        val useRail = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            screenWidth >= 600.dp
        val isNarrowPhone = screenWidth < 390.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                if (showFab) {
                    FloatingActionButton(
                        onClick = {
                            when (currentRoute) {
                                KartaDestination.CASH.route -> showAddCashSheet = true
                                KartaDestination.EWALLETS.route -> showAddEWalletSheet = true
                                KartaDestination.SUBSCRIPTIONS.route -> showAddSubscriptionSheet = true
                                KartaDestination.CARDS.route -> showAddCardDialog = true
                                else -> showAddExpenseSheet = true
                            }
                        },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = when (currentRoute) {
                                KartaDestination.CASH.route -> "Add cash"
                                KartaDestination.EWALLETS.route -> "Add e-wallet"
                                KartaDestination.SUBSCRIPTIONS.route -> "Add subscription"
                                KartaDestination.CARDS.route -> "Add card"
                                else -> "Add expense"
                            }
                        )
                    }
                }
            },
            bottomBar = {
                if (showChrome && !useRail) {
                    Column {
                        HorizontalDivider(
                            thickness = KartaHairlineBorderWidth,
                            color = MaterialTheme.colorScheme.outline
                        )
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            KartaDestination.entries.forEach { destination ->
                                val selected = currentRoute == destination.route
                                NavigationBarItem(
                                    selected = selected,
                                    alwaysShowLabel = true,
                                    onClick = {
                                        navController.navigate(destination.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = destination != KartaDestination.OVERVIEW &&
                                                    currentRoute != KartaDestination.SETTINGS.route
                                            }
                                            launchSingleTop = true
                                            restoreState = destination != KartaDestination.OVERVIEW &&
                                                destination != KartaDestination.SETTINGS
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = destination.icon,
                                            contentDescription = destination.label,
                                            modifier = Modifier.size(if (isNarrowPhone) 19.dp else 22.dp)
                                        )
                                    },
                                    label = {
                                        val labelFontSize = when {
                                            screenWidth < 360.dp -> 8.5.sp
                                            screenWidth < 410.dp -> 9.5.sp
                                            else -> 10.5.sp
                                        }
                                        Text(
                                            text = destination.shortLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = labelFontSize,
                                                letterSpacing = (-0.2).sp
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        KartaDestination.entries.forEach { destination ->
                            val selected = currentRoute == destination.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = destination != KartaDestination.OVERVIEW &&
                                                currentRoute != KartaDestination.SETTINGS.route
                                        }
                                        launchSingleTop = true
                                        restoreState = destination != KartaDestination.OVERVIEW &&
                                            destination != KartaDestination.SETTINGS
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = destination.icon,
                                        contentDescription = destination.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = destination.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        }
                    }
                    VerticalDivider(
                        thickness = KartaHairlineBorderWidth,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    SyncingTopBanner(isVisible = isBackgroundSyncing)

                    NavHost(
                        navController = navController,
                        startDestination = KartaDestination.OVERVIEW.route,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                    composable(KartaDestination.OVERVIEW.route) {
                        val viewModel: OverviewViewModel = viewModel(
                            factory = OverviewViewModel.provideFactory(
                                expenseRepository = expenseRepository,
                                cardRepository = cardRepository,
                                eWalletRepository = eWalletRepository,
                                cashRepository = cashRepository,
                                subscriptionRepository = subscriptionRepository,
                                transferRepository = transferRepository,
                                wishlistRepository = wishlistRepository,
                                splitRepository = splitRepository,
                                preferencesRepository = preferencesRepository
                            )
                        )
                        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                        OverviewScreen(
                            uiState = uiState,
                            username = username,
                            onTimeRangeSelected = viewModel::selectTimeRange,
                            onCategoryFilterSelected = viewModel::selectCategoryFilter,
                            onClearCategoryFilter = viewModel::clearCategoryFilter,
                            onExecuteTransfer = viewModel::executeTransfer,
                            onVerifyPin = authRepository::verifyPin,
                            onAddCoolingItem = viewModel::addCoolingItem,
                            onSkipWishlistItem = viewModel::skipWishlistItem,
                            onBuyWishlistItem = { item, paymentSelection ->
                                pendingWishlistBuy = PendingWishlistBuy(item, paymentSelection)
                                showAddExpenseSheet = true
                            },
                            onRestoreWishlistItem = viewModel::restoreWishlistItem,
                            onMarkSplitPaid = viewModel::markSplitPaid,
                            onRetry = viewModel::retry,
                            openWishlistSignal = openImpulseHoldSignal,
                            onConsumeWishlistSignal = onConsumeImpulseHoldSignal
                        )
                    }

                    composable(KartaDestination.CASH.route) {
                        val cashViewModel: CashViewModel = viewModel(
                            factory = CashViewModel.provideFactory(cashRepository)
                        )
                        val uiState by cashViewModel.uiState.collectAsStateWithLifecycle()

                        CashScreen(
                            uiState = uiState,
                            onOpenAddCash = { showAddCashSheet = true },
                            onDeleteCashEntry = cashViewModel::deleteCashEntry
                        )
                    }

                    composable(KartaDestination.EWALLETS.route) {
                        val eWalletViewModel: EWalletViewModel = viewModel(
                            factory = EWalletViewModel.provideFactory(eWalletRepository)
                        )
                        val uiState by eWalletViewModel.uiState.collectAsStateWithLifecycle()

                        EWalletScreen(
                            uiState = uiState,
                            onUpdateBalance = eWalletViewModel::updateBalance,
                            onDeleteEWallet = eWalletViewModel::deleteEWallet
                        )
                    }

                    composable(KartaDestination.CARDS.route) {
                        val cardsViewModel: CardsViewModel = viewModel(
                            factory = CardsViewModel.provideFactory(cardRepository)
                        )
                        val summaries by cardsViewModel.cardSummaries.collectAsStateWithLifecycle()

                        CardsScreen(
                            summaries = summaries,
                            showAddDialog = showAddCardDialog,
                            onOpenAddDialog = { showAddCardDialog = true },
                            onDismissAddDialog = { showAddCardDialog = false },
                            onCardClick = { cardId ->
                                navController.navigate("card_detail/$cardId")
                            },
                            onAddCard = cardsViewModel::addCard,
                            onDeleteCard = cardsViewModel::deleteCard
                        )
                    }

                    composable(
                        route = CARD_DETAIL_ROUTE,
                        arguments = listOf(navArgument("cardId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val cardId = backStackEntry.arguments?.getLong("cardId") ?: return@composable
                        val cardsViewModel: CardsViewModel = viewModel(
                            factory = CardsViewModel.provideFactory(cardRepository)
                        )
                        val detail by cardsViewModel.observeCardDetail(cardId)
                            .collectAsStateWithLifecycle(initialValue = null)

                        CardDetailScreen(
                            detail = detail,
                            onUpdateDebitBalance = cardsViewModel::updateDebitCardBalance,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(KartaDestination.SUBSCRIPTIONS.route) {
                        val subscriptionsViewModel: SubscriptionsViewModel = viewModel(
                            factory = SubscriptionsViewModel.provideFactory(
                                subscriptionRepository = subscriptionRepository,
                                cardRepository = cardRepository,
                                eWalletRepository = eWalletRepository
                            )
                        )
                        val uiState by subscriptionsViewModel.uiState.collectAsStateWithLifecycle()

                        SubscriptionsScreen(
                            uiState = uiState,
                            onUpdateSubscription = subscriptionsViewModel::updateSubscription,
                            onDeleteSubscription = subscriptionsViewModel::deleteSubscription
                        )
                    }

                    composable(KartaDestination.SETTINGS.route) {
                        val context = LocalContext.current
                        val isBiometricSupported = remember(context) {
                            BiometricAuthHelper.isBiometricAvailable(context)
                        }
                        val settingsViewModel: SettingsViewModel = viewModel(
                            factory = SettingsViewModel.provideFactory(
                                preferencesRepository = preferencesRepository,
                                cloudSyncRepository = cloudSyncRepository,
                                authRepository = authRepository,
                                isBiometricSupported = isBiometricSupported
                            )
                        )
                        val state by settingsViewModel.uiState.collectAsStateWithLifecycle()

                        SettingsScreen(
                            state = state,
                            onThemeModeSelected = settingsViewModel::setThemeMode,
                            onAccentColorSelected = settingsViewModel::setAccentColor,
                            onCurrencySelected = settingsViewModel::setCurrency,
                            onBudgetCycleSelected = settingsViewModel::setBudgetCycle,
                            onSmartCaptureToggle = settingsViewModel::setSmartCaptureEnabled,
                            onSmartCaptureAutoLogToggle = settingsViewModel::setSmartCaptureAutoLog,
                            onStartEditProfile = settingsViewModel::startEditingProfile,
                            onCancelEditProfile = settingsViewModel::cancelEditingProfile,
                            onUsernameChange = settingsViewModel::onUsernameDraftChange,
                            onSaveProfile = settingsViewModel::saveProfile,
                            onBiometricToggle = settingsViewModel::setBiometricEnabled,
                            onSignOut = settingsViewModel::requestSignOut,
                            onSyncAndSignOut = settingsViewModel::syncAndSignOut,
                            onSignOutAnyway = settingsViewModel::confirmSignOutAnyway,
                            onDismissSignOutDialog = settingsViewModel::dismissSignOutDialog,
                            onClearTransientMessages = settingsViewModel::clearTransientMessages
                        )
                    }
                }
                }
            }
        }
    }

    if (showAddExpenseSheet) {
        val addExpenseViewModel: AddExpenseViewModel = viewModel(
            factory = AddExpenseViewModel.provideFactory(
                expenseRepository = expenseRepository,
                cardRepository = cardRepository,
                cashRepository = cashRepository,
                eWalletRepository = eWalletRepository,
                splitRepository = splitRepository,
                wishlistRepository = wishlistRepository,
                preferencesRepository = preferencesRepository
            )
        )
        LaunchedEffect(pendingWishlistBuy) {
            pendingWishlistBuy?.let { pending ->
                addExpenseViewModel.prefillForWishlist(
                    wishlistItemId = pending.item.id,
                    title = pending.item.itemName,
                    price = pending.item.price,
                    paymentSelection = pending.paymentSelection
                )
                pendingWishlistBuy = null
            }
        }
        LaunchedEffect(activeNotificationDraft) {
            activeNotificationDraft?.let { draft ->
                addExpenseViewModel.prefillFromNotification(
                    amount = draft.amount,
                    note = draft.note,
                    provider = draft.provider
                )
                activeNotificationDraft = null
            }
        }
        AddExpenseBottomSheet(
            viewModel = addExpenseViewModel,
            onDismiss = { showAddExpenseSheet = false }
        )
    }

    if (showAddCashSheet) {
        val cashViewModel: CashViewModel = viewModel(
            factory = CashViewModel.provideFactory(cashRepository)
        )
        AddCashBottomSheet(
            onDismiss = { showAddCashSheet = false },
            onConfirm = cashViewModel::addCash
        )
    }

    if (showAddEWalletSheet) {
        val eWalletViewModel: EWalletViewModel = viewModel(
            factory = EWalletViewModel.provideFactory(eWalletRepository)
        )
        AddEWalletSheet(
            onDismiss = { showAddEWalletSheet = false },
            onConfirm = eWalletViewModel::addEWallet
        )
    }

    if (showAddSubscriptionSheet) {
        val addSubscriptionViewModel: AddSubscriptionViewModel = viewModel(
            factory = AddSubscriptionViewModel.provideFactory(
                subscriptionRepository = subscriptionRepository,
                cardRepository = cardRepository,
                eWalletRepository = eWalletRepository
            )
        )
        AddSubscriptionBottomSheet(
            viewModel = addSubscriptionViewModel,
            onDismiss = { showAddSubscriptionSheet = false }
        )
    }
}
