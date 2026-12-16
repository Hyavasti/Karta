package com.karta.budget.ui.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.repository.CardRepository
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
    private val cardRepository: CardRepository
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
                cardRepository.observeAllCards()
            ) { totalAmount, breakdown, expenses, customLabels, cards ->
                val cardTags = cards.associate { card ->
                    card.id to "${card.cardName} • ${card.lastFourDigits}"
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
                        cardTagsById = cardTags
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
            cardRepository: CardRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(OverviewViewModel::class.java)) {
                    return OverviewViewModel(expenseRepository, cardRepository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
