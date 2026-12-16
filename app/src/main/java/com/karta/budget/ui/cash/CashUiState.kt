package com.karta.budget.ui.cash

import com.karta.budget.data.local.entity.CashEntryEntity
import com.karta.budget.data.local.entity.ExpenseEntity

sealed interface CashTimelineItem {
    val key: String
    val timestamp: Long

    data class CashIn(val entry: CashEntryEntity) : CashTimelineItem {
        override val key: String = "cash_in_${entry.id}"
        override val timestamp: Long = entry.timestamp
    }

    data class CashExpense(val expense: ExpenseEntity) : CashTimelineItem {
        override val key: String = "cash_out_${expense.id}"
        override val timestamp: Long = expense.timestamp
    }
}

data class CashUiState(
    val availableBalance: Double = 0.0,
    val totalCashAdded: Double = 0.0,
    val totalCashSpent: Double = 0.0,
    val timelineItems: List<CashTimelineItem> = emptyList(),
    val isLoading: Boolean = true
)
