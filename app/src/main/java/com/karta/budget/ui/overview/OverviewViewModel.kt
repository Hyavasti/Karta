package com.karta.budget.ui.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.EWalletRepository
import com.karta.budget.data.repository.ExpenseRepository
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.domain.model.TimeRangeFilter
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
    private val eWalletRepository: EWalletRepository
) : ViewModel() {

    private val selectedRange = MutableStateFlow(TimeRangeFilter.LAST_7_DAYS)
    private val selectedCategoryFilter = MutableStateFlow<OverviewCategoryFilter>(OverviewCategoryFilter.All)
    private val retryTrigger = MutableStateFlow(0)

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
                cardRepository.observeAllCards(),
                eWalletRepository.observeAllEWallets()
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val totalAmount = values[0] as Double
                @Suppress("UNCHECKED_CAST")
                val breakdown = values[1] as List<com.karta.budget.domain.model.CategoryTotal>
                @Suppress("UNCHECKED_CAST")
                val expenses = values[2] as List<com.karta.budget.data.local.entity.ExpenseEntity>
                @Suppress("UNCHECKED_CAST")
                val customLabels = values[3] as List<String>
                @Suppress("UNCHECKED_CAST")
                val cards = values[4] as List<com.karta.budget.data.local.entity.CardEntity>
                @Suppress("UNCHECKED_CAST")
                val eWallets = values[5] as List<com.karta.budget.data.local.entity.EWalletEntity>

                val cardTags = cards.associate { card ->
                    card.id to "${card.cardName} • ${card.lastFourDigits}"
                }
                val eWalletTags = eWallets.associate { wallet ->
                    wallet.id to wallet.displayName()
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
            eWalletRepository: EWalletRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(OverviewViewModel::class.java)) {
                    return OverviewViewModel(expenseRepository, cardRepository, eWalletRepository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
