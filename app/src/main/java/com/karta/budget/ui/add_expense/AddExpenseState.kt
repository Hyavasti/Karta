package com.karta.budget.ui.add_expense

import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.CardEntity
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.ui.components.PaymentMethodType
import java.time.LocalDate
import java.time.ZoneId

enum class AddExpenseStep {
    DETAILS,
    CLASSIFY_AND_CARD
}

data class InsufficientFundsInfo(
    val expenseAmount: Double,
    val paymentMethodLabel: String,
    val availableBalance: Double
)

data class SplitShareDraft(
    val id: String,
    val personName: String,
    val amount: Double
)

data class AddExpenseState(
    val step: AddExpenseStep = AddExpenseStep.DETAILS,
    val amountInput: String = "",
    val titleInput: String = "",
    val selectedDateMillis: Long = LocalDate.now()
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli(),
    val amountError: String? = null,
    val titleError: String? = null,
    val selectedCategory: ExpenseCategory = ExpenseCategory.FOOD,
    val customCategoryInput: String = "",
    val hasUserManuallyPickedCategory: Boolean = false,
    val isCategoryAutoDetected: Boolean = false,
    val selectedPaymentType: PaymentMethodType = PaymentMethodType.CASH,
    val selectedCardId: Long? = null,
    val selectedEWalletId: String? = null,
    val paymentMethodError: String? = null,
    val availableCards: List<CardEntity> = emptyList(),
    val cardSummaries: List<CardSummary> = emptyList(),
    val availableEWallets: List<EWalletWithSpend> = emptyList(),
    val availableCashBalance: Double = 0.0,
    val isSplitEnabled: Boolean = false,
    val splitFriendNameInput: String = "",
    val splitFriendAmountInput: String = "",
    val splitInputError: String? = null,
    val splitShares: List<SplitShareDraft> = emptyList(),
    val pendingWishlistItemId: String? = null,
    val insufficientFundsInfo: InsufficientFundsInfo? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null
)
