package com.karta.budget.ui.overview

import com.karta.budget.ui.settings.LocalAppCurrency

import android.content.res.Configuration
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.data.local.entity.WishlistEntity
import com.karta.budget.domain.model.CategoryTotal
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.domain.model.TimeRangeFilter
import com.karta.budget.ui.components.ChartFilterDropdown
import com.karta.budget.ui.components.ExpenseDonutChart
import com.karta.budget.ui.components.ExpenseListItem
import com.karta.budget.ui.components.ListCardSkeleton
import com.karta.budget.ui.components.OverviewChartSkeleton
import com.karta.budget.ui.components.skeleton.OverviewSkeleton
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.theme.accentColor

@Composable
fun OverviewScreen(
    uiState: OverviewUiState,
    username: String,
    onTimeRangeSelected: (TimeRangeFilter) -> Unit,
    onCategoryFilterSelected: (OverviewCategoryFilter) -> Unit,
    onClearCategoryFilter: () -> Unit,
    onExecuteTransfer: (String, String?, String, String?, Double, Double, String?) -> Unit,
    onAddCoolingItem: (String, Double, String, String?) -> Unit,
    onSkipWishlistItem: (WishlistEntity) -> Unit,
    onBuyWishlistItem: (WishlistEntity, ImpulsePaymentSelection?) -> Unit,
    onRestoreWishlistItem: (WishlistEntity) -> Unit,
    onMarkSplitPaid: (SplitEntity, String, String?, Double) -> Unit,
    onRetry: () -> Unit,
    onLogSimulatedExpense: (Double, String, ImpulsePaymentSelection) -> Unit = { _, _, _ -> },
    onNavigateToWallets: () -> Unit = {},
    onNavigateToSubscriptions: () -> Unit = {},
    isInitialSyncing: Boolean = false,
    openWishlistSignal: Int = 0,
    onConsumeWishlistSignal: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val portraitListState = rememberLazyListState()
    val leftPaneListState = rememberLazyListState()
    val rightPaneListState = rememberLazyListState()

    LaunchedEffect(Unit) {
        portraitListState.scrollToItem(0)
        leftPaneListState.scrollToItem(0)
        rightPaneListState.scrollToItem(0)
    }
    var showAffordabilitySheet by remember { mutableStateOf(false) }
    var showSafeToSpendBreakdown by remember { mutableStateOf(false) }
    var showTransferSheet by remember { mutableStateOf(false) }
    var showWishlistSheet by remember { mutableStateOf(false) }
    var showOwedToMeSheet by remember { mutableStateOf(false) }
    var pendingHoldPrefill by remember { mutableStateOf<Pair<Double, String>?>(null) }

    LaunchedEffect(openWishlistSignal) {
        if (openWishlistSignal > 0) {
            showWishlistSheet = true
            onConsumeWishlistSignal()
        }
    }

    val showSkeleton = uiState.isLoading || isInitialSyncing

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            maxWidth >= 600.dp

        Crossfade(targetState = showSkeleton, label = "overview_loading_crossfade") { loading ->
        if (loading) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header_loading") {
                    OverviewHeader(
                        username = username,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                item(key = "skeleton_overview") {
                    OverviewSkeleton(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        } else if (isTwoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left pane: Header and Donut Chart
                LazyColumn(
                    state = leftPaneListState,
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "header_land") {
                        OverviewHeader(
                            username = username,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    item(key = "safe_to_spend_land") {
                        SafeToSpendCard(
                            summary = uiState.safeToSpend,
                            streakDays = uiState.noSpendStreakDays,
                            onCheckAffordabilityClick = { showAffordabilitySheet = true },
                            onBreakdownClick = { showSafeToSpendBreakdown = true },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    item(key = "quick_actions_land") {
                        val coolingCount = uiState.wishlistItems.count { it.status == WishlistEntity.STATUS_COOLING }
                        OverviewQuickActionsRow(
                            coolingCount = coolingCount,
                            onTransferClick = { showTransferSheet = true },
                            onWishlistClick = { showWishlistSheet = true },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    if (uiState.unpaidSplits.isNotEmpty()) {
                        item(key = "owed_to_me_land") {
                            OwedToMeCard(
                                unpaidSplits = uiState.unpaidSplits,
                                onClick = { showOwedToMeSheet = true },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                    when (val content = uiState.content) {
                        OverviewContentState.Loading -> item(key = "loading_chart_land") {
                            OverviewChartSkeleton(modifier = Modifier.padding(horizontal = 16.dp))
                        }

                        is OverviewContentState.Error -> item(key = "error_land") {
                            OverviewErrorState(
                                message = content.message,
                                onRetry = onRetry,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        is OverviewContentState.Empty -> item(key = "donut_empty_land") {
                            DonutChartCard(
                                totalAmount = content.totalAmount,
                                breakdown = content.breakdown,
                                selectedRange = uiState.selectedRange,
                                selectedCategoryFilter = uiState.selectedCategoryFilter,
                                customOtherLabels = uiState.customOtherLabels,
                                selectedCategory = uiState.selectedCategory,
                                onTimeRangeSelected = onTimeRangeSelected,
                                onCategoryFilterSelected = onCategoryFilterSelected,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        is OverviewContentState.Populated -> item(key = "donut_pop_land") {
                            DonutChartCard(
                                totalAmount = content.totalAmount,
                                breakdown = content.breakdown,
                                selectedRange = uiState.selectedRange,
                                selectedCategoryFilter = uiState.selectedCategoryFilter,
                                customOtherLabels = uiState.customOtherLabels,
                                selectedCategory = uiState.selectedCategory,
                                onTimeRangeSelected = onTimeRangeSelected,
                                onCategoryFilterSelected = onCategoryFilterSelected,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }

                // Right pane: Expense feed
                LazyColumn(
                    state = rightPaneListState,
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (val content = uiState.content) {
                        OverviewContentState.Loading -> item(key = "loading_list_land") {
                            ListCardSkeleton(
                                count = 4,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        is OverviewContentState.Error -> Unit

                        is OverviewContentState.Empty -> {
                            item(key = "empty_land") {
                                OverviewEmptyState(
                                    isFilteredByCategory = content.isFilteredByCategory,
                                    selectedCategoryLabel = uiState.selectedCategoryFilter.label,
                                    selectedRange = uiState.selectedRange,
                                    onClearCategoryFilter = onClearCategoryFilter,
                                    onExpandTimeRange = { onTimeRangeSelected(TimeRangeFilter.LAST_30_DAYS) },
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }

                        is OverviewContentState.Populated -> {
                            items(
                                items = content.expenses,
                                key = { expense -> expense.id }
                            ) { expense ->
                                val cardTag = expense.eWalletId?.let { id ->
                                    content.eWalletTagsById[id]
                                } ?: expense.cardId?.let { id ->
                                    content.cardTagsById[id]
                                } ?: "Cash"

                                ExpenseListItem(
                                    expense = expense,
                                    cardTag = cardTag,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Portrait vertical stacked layout
            LazyColumn(
                state = portraitListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header") {
                    OverviewHeader(
                        username = username,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                item(key = "safe_to_spend") {
                    SafeToSpendCard(
                        summary = uiState.safeToSpend,
                        streakDays = uiState.noSpendStreakDays,
                        onCheckAffordabilityClick = { showAffordabilitySheet = true },
                        onBreakdownClick = { showSafeToSpendBreakdown = true },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                item(key = "quick_actions") {
                    val coolingCount = uiState.wishlistItems.count { it.status == WishlistEntity.STATUS_COOLING }
                    OverviewQuickActionsRow(
                        coolingCount = coolingCount,
                        onTransferClick = { showTransferSheet = true },
                        onWishlistClick = { showWishlistSheet = true },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                item(key = "connected_accounts") {
                    ConnectedAccountsStrip(
                        liquidBalance = uiState.safeToSpend.liquidBalance,
                        upcomingSubscriptionsTotal = uiState.safeToSpend.upcomingSubscriptionsTotal,
                        onWalletsClick = onNavigateToWallets,
                        onSubscriptionsClick = onNavigateToSubscriptions,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                if (uiState.unpaidSplits.isNotEmpty()) {
                    item(key = "owed_to_me") {
                        OwedToMeCard(
                            unpaidSplits = uiState.unpaidSplits,
                            onClick = { showOwedToMeSheet = true },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                when (val content = uiState.content) {
                    OverviewContentState.Loading -> {
                        item(key = "loading_overview") {
                            OverviewSkeleton(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }

                    is OverviewContentState.Error -> {
                        item(key = "error_state") {
                            OverviewErrorState(
                                message = content.message,
                                onRetry = onRetry,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    is OverviewContentState.Empty -> {
                        item(key = "donut_card_empty") {
                            DonutChartCard(
                                totalAmount = content.totalAmount,
                                breakdown = content.breakdown,
                                selectedRange = uiState.selectedRange,
                                selectedCategoryFilter = uiState.selectedCategoryFilter,
                                customOtherLabels = uiState.customOtherLabels,
                                selectedCategory = uiState.selectedCategory,
                                onTimeRangeSelected = onTimeRangeSelected,
                                onCategoryFilterSelected = onCategoryFilterSelected,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        item(key = "empty_state") {
                            OverviewEmptyState(
                                isFilteredByCategory = content.isFilteredByCategory,
                                selectedCategoryLabel = uiState.selectedCategoryFilter.label,
                                selectedRange = uiState.selectedRange,
                                onClearCategoryFilter = onClearCategoryFilter,
                                onExpandTimeRange = { onTimeRangeSelected(TimeRangeFilter.LAST_30_DAYS) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    is OverviewContentState.Populated -> {
                        item(key = "donut_card_populated") {
                            DonutChartCard(
                                totalAmount = content.totalAmount,
                                breakdown = content.breakdown,
                                selectedRange = uiState.selectedRange,
                                selectedCategoryFilter = uiState.selectedCategoryFilter,
                                customOtherLabels = uiState.customOtherLabels,
                                selectedCategory = uiState.selectedCategory,
                                onTimeRangeSelected = onTimeRangeSelected,
                                onCategoryFilterSelected = onCategoryFilterSelected,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        items(
                            items = content.expenses,
                            key = { expense -> expense.id }
                        ) { expense ->
                            val cardTag = expense.eWalletId?.let { id ->
                                content.eWalletTagsById[id]
                            } ?: expense.cardId?.let { id ->
                                content.cardTagsById[id]
                            } ?: "Cash"

                            ExpenseListItem(
                                expense = expense,
                                cardTag = cardTag,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showAffordabilitySheet) {
        AffordabilityCheckSheet(
            availableCash = uiState.availableCashBalance,
            eWallets = uiState.eWalletsWithSpend,
            cards = uiState.cardSummaries,
            upcomingSubscriptionsTotal = uiState.safeToSpend.upcomingSubscriptionsTotal,
            safeToSpend = uiState.safeToSpend,
            onLogAsExpense = { amount, itemName, recommendedPayment ->
                showAffordabilitySheet = false
                onLogSimulatedExpense(amount, itemName, recommendedPayment)
            },
            onPutOnHold = { amount, itemName ->
                showAffordabilitySheet = false
                pendingHoldPrefill = amount to itemName
                showWishlistSheet = true
            },
            onDismiss = { showAffordabilitySheet = false }
        )
    }

    if (showSafeToSpendBreakdown) {
        SafeToSpendBreakdownSheet(
            summary = uiState.safeToSpend,
            availableCash = uiState.availableCashBalance,
            eWallets = uiState.eWalletsWithSpend,
            cards = uiState.cardSummaries,
            onDismiss = { showSafeToSpendBreakdown = false }
        )
    }

    if (showOwedToMeSheet) {
        OwedToMeSheet(
            unpaidSplits = uiState.unpaidSplits,
            eWallets = uiState.eWalletsWithSpend,
            cards = uiState.cardSummaries,
            onMarkPaid = onMarkSplitPaid,
            onDismiss = { showOwedToMeSheet = false }
        )
    }

    if (showTransferSheet) {
        TransferSheet(
            availableCash = uiState.availableCashBalance,
            eWallets = uiState.eWalletsWithSpend,
            cards = uiState.cardSummaries,
            transfers = uiState.transfers,
            onDismiss = { showTransferSheet = false },
            onConfirmTransfer = { fromType, fromId, toType, toId, amount, feeAmount, note ->
                onExecuteTransfer(fromType, fromId, toType, toId, amount, feeAmount, note)
                scope.launch {
                    snackbarHostState.showSnackbar("Transfer completed")
                }
            }
        )
    }

    if (showWishlistSheet) {
        ImpulseWishlistSheet(
            items = uiState.wishlistItems,
            savedByWaitingTotal = uiState.savedByWaitingTotal,
            safeToSpend = uiState.safeToSpend,
            noSpendStreakDays = uiState.noSpendStreakDays,
            availableCashBalance = uiState.availableCashBalance,
            eWalletsWithSpend = uiState.eWalletsWithSpend,
            cardSummaries = uiState.cardSummaries,
            defaultPaymentSelection = uiState.defaultImpulsePayment,
            initialItemName = pendingHoldPrefill?.second,
            initialPrice = pendingHoldPrefill?.first,
            onAddCoolingItem = onAddCoolingItem,
            onBuyNow = { item, paymentSelection ->
                pendingHoldPrefill = null
                onBuyWishlistItem(item, paymentSelection)
                showWishlistSheet = false
            },
            onSkipIt = onSkipWishlistItem,
            onRestoreSkippedItem = onRestoreWishlistItem,
            onDismiss = {
                pendingHoldPrefill = null
                showWishlistSheet = false
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp)
        )
    }
}

@Composable
private fun OverviewHeader(
    username: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "Karta",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (username.isNotBlank()) "Hi, $username" else "Welcome back",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Spending overview",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DonutChartCard(
    totalAmount: Double,
    breakdown: List<CategoryTotal>,
    selectedRange: TimeRangeFilter,
    selectedCategoryFilter: OverviewCategoryFilter,
    customOtherLabels: List<String>,
    selectedCategory: ExpenseCategory?,
    onTimeRangeSelected: (TimeRangeFilter) -> Unit,
    onCategoryFilterSelected: (OverviewCategoryFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryOptions = buildList {
        add(OverviewCategoryFilter.All)
        ExpenseCategory.entries.forEach { add(OverviewCategoryFilter.Standard(it)) }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 22.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartFilterDropdown(
                    selectedLabel = selectedRange.dropdownLabel(),
                    options = TimeRangeFilter.entries,
                    optionLabel = { it.dropdownLabel() },
                    isSelected = { it == selectedRange },
                    onOptionSelected = onTimeRangeSelected,
                    contentDescription = "Time range filter: ${selectedRange.dropdownLabel()}",
                    modifier = Modifier.weight(1f)
                )

                ChartFilterDropdown(
                    selectedLabel = selectedCategoryFilter.label,
                    options = categoryOptions,
                    optionLabel = { it.label },
                    isSelected = { it == selectedCategoryFilter },
                    onOptionSelected = onCategoryFilterSelected,
                    contentDescription = "Category filter: ${selectedCategoryFilter.label}",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            ExpenseDonutChart(
                totalAmount = totalAmount,
                breakdown = breakdown,
                selectedCategory = selectedCategory
            )

            if (breakdown.isNotEmpty()) {
                Spacer(modifier = Modifier.height(20.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val currency = LocalAppCurrency.current
                    breakdown.take(4).forEach { item ->
                        val formatted = currency.format(item.totalAmount)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(item.category.accentColor())
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${item.category.displayName} ",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatted,
                                style = KartaNumericTextStyles.captionAmount,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewChartPlaceholder(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}

@Composable
private fun OverviewListPlaceholder(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(3) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
            ) {}
        }
    }
}

@Composable
private fun OverviewEmptyState(
    isFilteredByCategory: Boolean,
    selectedCategoryLabel: String,
    selectedRange: TimeRangeFilter,
    onClearCategoryFilter: () -> Unit,
    onExpandTimeRange: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isFilteredByCategory) {
                    "No $selectedCategoryLabel expenses"
                } else {
                    "No expenses yet"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isFilteredByCategory) {
                    "Nothing matched this category in the selected window."
                } else {
                    "Expenses recorded for this period will appear here with a category breakdown."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (isFilteredByCategory) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onClearCategoryFilter,
                    shape = CircleShape,
                    border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text(text = "Clear category filter")
                }
            } else if (selectedRange != TimeRangeFilter.LAST_30_DAYS) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onExpandTimeRange,
                    shape = CircleShape,
                    border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text(text = "View Last Month")
                }
            }
        }
    }
}

@Composable
private fun OverviewErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = onRetry,
                shape = CircleShape,
                border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Text(text = "Try again")
            }
        }
    }
}

private fun TimeRangeFilter.dropdownLabel(): String = when (this) {
    TimeRangeFilter.TODAY -> "Today"
    TimeRangeFilter.LAST_3_DAYS -> "Last 3 Days"
    TimeRangeFilter.LAST_7_DAYS -> "Last Week"
    TimeRangeFilter.LAST_30_DAYS -> "Last Month"
}
