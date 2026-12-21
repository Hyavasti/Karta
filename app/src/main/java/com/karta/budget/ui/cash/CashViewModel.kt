package com.karta.budget.ui.cash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.repository.CashRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CashViewModel(
    private val cashRepository: CashRepository
) : ViewModel() {

    val uiState: StateFlow<CashUiState> = combine(
        cashRepository.observeAvailableCashBalance(),
        cashRepository.observeTotalCashAdded(),
        cashRepository.observeTotalCashSpent(),
        cashRepository.observeCashEntries(),
        cashRepository.observeCashExpenses()
    ) { availableBalance, totalAdded, totalSpent, entries, expenses ->
        val timeline = buildList {
            entries.forEach { add(CashTimelineItem.CashIn(it)) }
            expenses.forEach { add(CashTimelineItem.CashExpense(it)) }
        }.sortedByDescending { it.timestamp }

        CashUiState(
            availableBalance = availableBalance,
            totalCashAdded = totalAdded,
            totalCashSpent = totalSpent,
            timelineItems = timeline,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CashUiState()
    )

    fun addCash(amount: Double, source: String?) {
        viewModelScope.launch {
            cashRepository.addCashEntry(amount = amount, source = source)
        }
    }

    fun deleteCashEntry(entryId: Long) {
        viewModelScope.launch {
            cashRepository.deleteCashEntry(entryId)
        }
    }

    companion object {
        fun provideFactory(
            cashRepository: CashRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(CashViewModel::class.java)) {
                    return CashViewModel(cashRepository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
