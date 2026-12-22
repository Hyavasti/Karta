package com.karta.budget.ui.overview

import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.SplitEntity
import com.karta.budget.data.local.entity.TransferEntity
import com.karta.budget.data.local.entity.WishlistEntity
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.domain.model.CategoryTotal
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.domain.model.TimeRangeFilter

sealed interface OverviewCategoryFilter {
    val label: String

    data object All : OverviewCategoryFilter {
        override val label: String = "All Categories"
    }

    data class Standard(val category: ExpenseCategory) : OverviewCategoryFilter {
        override val label: String = category.displayName
    }

    data class CustomOther(val customLabel: String) : OverviewCategoryFilter {
        override val label: String = "Other: $customLabel"
    }
}

data class OverviewUiState(
    val selectedRange: TimeRangeFilter = TimeRangeFilter.LAST_7_DAYS,
    val selectedCategoryFilter: OverviewCategoryFilter = OverviewCategoryFilter.All,
    val customOtherLabels: List<String> = emptyList(),
    val safeToSpend: SafeToSpendSummary = SafeToSpendSummary(),
    val availableCashBalance: Double = 0.0,
    val eWalletsWithSpend: List<EWalletWithSpend> = emptyList(),
    val cardSummaries: List<CardSummary> = emptyList(),
    val noSpendStreakDays: Int = 0,
    val wishlistItems: List<WishlistEntity> = emptyList(),
    val savedByWaitingTotal: Double = 0.0,
    val defaultImpulsePayment: ImpulsePaymentSelection = ImpulsePaymentSelection.Cash,
    val unpaidSplits: List<SplitEntity> = emptyList(),
    val transfers: List<TransferEntity> = emptyList(),
    val content: OverviewContentState = OverviewContentState.Loading
) {
    val isLoading: Boolean
        get() = content is OverviewContentState.Loading

    val selectedCategory: ExpenseCategory?
        get() = when (val filter = selectedCategoryFilter) {
            OverviewCategoryFilter.All -> null
            is OverviewCategoryFilter.Standard -> filter.category
            is OverviewCategoryFilter.CustomOther -> ExpenseCategory.OTHER
        }
}

sealed interface OverviewContentState {
    data object Loading : OverviewContentState

    data class Empty(
        val totalAmount: Double,
        val breakdown: List<CategoryTotal>,
        val isFilteredByCategory: Boolean
    ) : OverviewContentState

    data class Populated(
        val totalAmount: Double,
        val breakdown: List<CategoryTotal>,
        val expenses: List<ExpenseEntity>,
        val cardTagsById: Map<Long, String>,
        val eWalletTagsById: Map<String, String> = emptyMap()
    ) : OverviewContentState

    data class Error(
        val message: String
    ) : OverviewContentState
}
