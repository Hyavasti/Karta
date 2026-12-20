package com.karta.budget.ui.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.CashRepository
import com.karta.budget.data.repository.EWalletRepository
import com.karta.budget.data.repository.ExpenseRepository
import com.karta.budget.data.repository.SubscriptionRepository
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.domain.model.CategoryTotal
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.domain.model.TimeRangeFilter
import com.karta.budget.ui.settings.UserPreferences
import com.karta.budget.ui.settings.UserPreferencesRepository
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
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedRange = MutableStateFlow(TimeRangeFilter.LAST_7_DAYS)
    private val selectedCategoryFilter = MutableStateFlow<OverviewCategoryFilter>(OverviewCategoryFilter.All)
    private val retryTrigger = MutableStateFlow(0)

    private data class BudgetSnapshot(
        val availableCash: Double,
        val eWallets: List<EWalletWithSpend>,
        val cards: List<CardSummary>,
        val safeToSpend: SafeToSpendSummary
    )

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
        BudgetSnapshot(
            availableCash = availableCash,
            eWallets = eWallets,
            cards = cards,
            safeToSpend = safeToSpend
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
                budgetSnapshotFlow
            ) { totalAmount, breakdown, expenses, customLabels, snapshot ->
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

    companion object {
        fun provideFactory(
            expenseRepository: ExpenseRepository,
            cardRepository: CardRepository,
            eWalletRepository: EWalletRepository,
            cashRepository: CashRepository,
            subscriptionRepository: SubscriptionRepository,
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
                        preferencesRepository = preferencesRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
