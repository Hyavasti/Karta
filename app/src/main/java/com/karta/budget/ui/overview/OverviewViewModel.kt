package com.karta.budget.ui.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.data.local.entity.TransferEntity
import com.karta.budget.data.local.entity.WishlistEntity
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.CashRepository
import com.karta.budget.data.repository.EWalletRepository
import com.karta.budget.data.repository.ExpenseRepository
import com.karta.budget.data.repository.SplitRepository
import com.karta.budget.data.repository.SubscriptionRepository
import com.karta.budget.data.repository.TransferRepository
import com.karta.budget.data.repository.WishlistRepository
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.domain.model.CategoryTotal
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.domain.model.TimeRangeFilter
import com.karta.budget.ui.settings.UserPreferences
import com.karta.budget.ui.settings.UserPreferencesRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class OverviewViewModel(
    private val expenseRepository: ExpenseRepository,
    private val cardRepository: CardRepository,
    private val eWalletRepository: EWalletRepository,
    private val cashRepository: CashRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val transferRepository: TransferRepository,
    private val wishlistRepository: WishlistRepository,
    private val splitRepository: SplitRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedRange = MutableStateFlow(TimeRangeFilter.LAST_7_DAYS)
    private val selectedCategoryFilter = MutableStateFlow<OverviewCategoryFilter>(OverviewCategoryFilter.All)
    private val retryTrigger = MutableStateFlow(0)

    private data class BudgetSnapshot(
        val availableCash: Double,
        val eWallets: List<EWalletWithSpend>,
        val cards: List<CardSummary>,
        val safeToSpend: SafeToSpendSummary,
        val isBiometricEnabled: Boolean,
        val defaultImpulsePayment: ImpulsePaymentSelection
    )

    private data class SmartToolsSnapshot(
        val noSpendStreakDays: Int = 0,
        val wishlistItems: List<WishlistEntity> = emptyList(),
        val savedByWaitingTotal: Double = 0.0,
        val unpaidSplits: List<SplitEntity> = emptyList(),
        val transfers: List<TransferEntity> = emptyList()
    )

    private val smartToolsSnapshotFlow = combine(
        expenseRepository.observeFilteredExpenses(TimeRangeFilter.LAST_30_DAYS),
        wishlistRepository.observeAllItems(),
        wishlistRepository.observeSavedByWaitingTotal(),
        splitRepository.observeUnpaidSplits(),
        transferRepository.observeAllTransfers()
    ) { recentExpenses, wishlistItems, savedByWaiting, unpaidSplits, transfers ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val nonEssentialDates = recentExpenses
            .filter { it.category != ExpenseCategory.UTILITIES && it.title != "Transfer Fee" }
            .map { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
            .toSet()

        var streak = 0
        var cursor = today
        while (streak < 30 && cursor !in nonEssentialDates) {
            streak++
            cursor = cursor.minusDays(1)
        }

        SmartToolsSnapshot(
            noSpendStreakDays = streak,
            wishlistItems = wishlistItems,
            savedByWaitingTotal = savedByWaiting,
            unpaidSplits = unpaidSplits,
            transfers = transfers
        )
    }

    private val budgetSnapshotFlow = combine(
        cashRepository.observeAvailableCashBalance(),
        eWalletRepository.observeAllEWalletsWithSpend(),
        cardRepository.observeAllCardSummaries(),
        subscriptionRepository.observeAllSubscriptions(),
        preferencesRepository.preferencesFlow
    ) { availableCash, eWallets, cards, subscriptions, prefs ->
        val safeToSpend = AffordabilityCalculator.calculateSafeToSpend(
            availableCash = availableCash,
            eWallets = eWallets,
            cards = cards,
            subscriptions = subscriptions,
            cycleType = prefs.budgetCycleType,
            customPaydayDay = prefs.customPaydayDay
        )
        val defaultImpulsePayment = when (prefs.lastPaymentType) {
            "CARD" -> {
                val card = prefs.lastPaymentCardId?.let { id ->
                    cards.firstOrNull { it.card.id == id }?.card
                }
                if (card != null) {
                    ImpulsePaymentSelection.Card(cardId = card.id, isDebit = card.isDebit)
                } else {
                    ImpulsePaymentSelection.Cash
                }
            }
            "EWALLET" -> {
                val wallet = prefs.lastPaymentEWalletId?.let { id ->
                    eWallets.firstOrNull { it.eWallet.id == id }?.eWallet
                }
                if (wallet != null) {
                    ImpulsePaymentSelection.EWallet(eWalletId = wallet.id)
                } else {
                    ImpulsePaymentSelection.Cash
                }
            }
            else -> ImpulsePaymentSelection.Cash
        }
        BudgetSnapshot(
            availableCash = availableCash,
            eWallets = eWallets,
            cards = cards,
            safeToSpend = safeToSpend,
            isBiometricEnabled = prefs.biometricEnabled,
            defaultImpulsePayment = defaultImpulsePayment
        )
    }

    val uiState: StateFlow<OverviewUiState> =
        combine(selectedRange, selectedCategoryFilter, retryTrigger) { range, categoryFilter, _ ->
            range to categoryFilter
        }.flatMapLatest { (range, categoryFilter) ->
            val categoryParam = when (categoryFilter) {
                OverviewCategoryFilter.All -> null
                is OverviewCategoryFilter.Standard -> categoryFilter.category
                is OverviewCategoryFilter.CustomOther -> ExpenseCategory.OTHER
            }
            val customLabelParam = (categoryFilter as? OverviewCategoryFilter.CustomOther)?.customLabel

            combine(
                expenseRepository.observeTotalForRange(range),
                expenseRepository.observeCategoryBreakdown(range),
                expenseRepository.observeFilteredExpenses(range, categoryParam, customLabelParam),
                expenseRepository.observeCustomOtherLabels(),
                budgetSnapshotFlow,
                smartToolsSnapshotFlow
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val totalAmount = values[0] as Double
                @Suppress("UNCHECKED_CAST")
                val breakdown = values[1] as List<CategoryTotal>
                @Suppress("UNCHECKED_CAST")
                val expenses = values[2] as List<ExpenseEntity>
                @Suppress("UNCHECKED_CAST")
                val customLabels = values[3] as List<String>
                val snapshot = values[4] as BudgetSnapshot
                val smartTools = values[5] as SmartToolsSnapshot

                val cardTags = snapshot.cards.associate { summary ->
                    summary.card.id to "${summary.card.cardName} • ${summary.card.lastFourDigits}"
                }
                val eWalletTags = snapshot.eWallets.associate { walletWithSpend ->
                    walletWithSpend.eWallet.id to walletWithSpend.eWallet.displayName()
                }
                val displayedTotal = if (categoryFilter == OverviewCategoryFilter.All) {
                    totalAmount
                } else {
                    expenses.sumOf { it.amount }
                }

                val content = if (expenses.isEmpty()) {
                    OverviewContentState.Empty(
                        totalAmount = displayedTotal,
                        breakdown = breakdown,
                        isFilteredByCategory = categoryFilter != OverviewCategoryFilter.All
                    )
                } else {
                    OverviewContentState.Populated(
                        totalAmount = displayedTotal,
                        breakdown = breakdown,
                        expenses = expenses,
                        cardTagsById = cardTags,
                        eWalletTagsById = eWalletTags
                    )
                }

                OverviewUiState(
                    selectedRange = range,
                    selectedCategoryFilter = categoryFilter,
                    customOtherLabels = customLabels,
                    safeToSpend = snapshot.safeToSpend,
                    availableCashBalance = snapshot.availableCash,
                    eWalletsWithSpend = snapshot.eWallets,
                    cardSummaries = snapshot.cards,
                    noSpendStreakDays = smartTools.noSpendStreakDays,
                    wishlistItems = smartTools.wishlistItems,
                    savedByWaitingTotal = smartTools.savedByWaitingTotal,
                    defaultImpulsePayment = snapshot.defaultImpulsePayment,
                    unpaidSplits = smartTools.unpaidSplits,
                    transfers = smartTools.transfers,
                    isBiometricEnabled = snapshot.isBiometricEnabled,
                    content = content
                )
            }.catch {
                emit(
                    OverviewUiState(
                        selectedRange = range,
                        selectedCategoryFilter = categoryFilter,
                        content = OverviewContentState.Error(
                            message = "Couldn't load your expenses right now."
                        )
                    )
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = OverviewUiState()
        )

    fun selectTimeRange(range: TimeRangeFilter) {
        selectedRange.value = range
    }

    fun selectCategoryFilter(filter: OverviewCategoryFilter) {
        selectedCategoryFilter.value = filter
    }

    fun clearCategoryFilter() {
        selectedCategoryFilter.value = OverviewCategoryFilter.All
    }

    fun retry() {
        retryTrigger.value += 1
    }

    fun executeTransfer(
        fromType: String,
        fromId: String?,
        toType: String,
        toId: String?,
        amount: Double,
        feeAmount: Double,
        note: String?
    ) {
        viewModelScope.launch {
            transferRepository.executeTransfer(
                fromType = fromType,
                fromId = fromId,
                toType = toType,
                toId = toId,
                amount = amount,
                feeAmount = feeAmount,
                note = note
            )
        }
    }

    fun addCoolingItem(
        itemName: String,
        price: Double,
        category: String,
        reasonTag: String? = null
    ) {
        viewModelScope.launch {
            wishlistRepository.addCoolingItem(itemName, price, category, reasonTag)
        }
    }

    fun skipWishlistItem(item: WishlistEntity) {
        viewModelScope.launch {
            wishlistRepository.markSkipped(item)
        }
    }

    fun buyWishlistItem(item: WishlistEntity) {
        viewModelScope.launch {
            wishlistRepository.markBought(item)
        }
    }

    fun restoreWishlistItem(item: WishlistEntity) {
        viewModelScope.launch {
            wishlistRepository.restoreToCooling(item)
        }
    }

    fun markSplitPaid(split: SplitEntity, paidToType: String, paidToId: String?) {
        viewModelScope.launch {
            splitRepository.markSplitPaid(split, paidToType, paidToId)
        }
    }

    companion object {
        fun provideFactory(
            expenseRepository: ExpenseRepository,
            cardRepository: CardRepository,
            eWalletRepository: EWalletRepository,
            cashRepository: CashRepository,
            subscriptionRepository: SubscriptionRepository,
            transferRepository: TransferRepository,
            wishlistRepository: WishlistRepository,
            splitRepository: SplitRepository,
            preferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(OverviewViewModel::class.java)) {
                    return OverviewViewModel(
                        expenseRepository = expenseRepository,
                        cardRepository = cardRepository,
                        eWalletRepository = eWalletRepository,
                        cashRepository = cashRepository,
                        subscriptionRepository = subscriptionRepository,
                        transferRepository = transferRepository,
                        wishlistRepository = wishlistRepository,
                        splitRepository = splitRepository,
                        preferencesRepository = preferencesRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
