package com.karta.budget.ui.add_expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.CashRepository
import com.karta.budget.data.repository.EWalletRepository
import com.karta.budget.data.repository.ExpenseRepository
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.components.PaymentMethodType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AddExpenseViewModel(
    private val expenseRepository: ExpenseRepository,
    private val cardRepository: CardRepository,
    private val cashRepository: CashRepository,
    private val eWalletRepository: EWalletRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AddExpenseState())
    val state: StateFlow<AddExpenseState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            cardRepository.observeAllCardSummaries().collect { summaries ->
                _state.update {
                    it.copy(
                        cardSummaries = summaries,
                        availableCards = summaries.map { summary -> summary.card }
                    )
                }
            }
        }
        viewModelScope.launch {
            cashRepository.observeAvailableCashBalance().collect { balance ->
                _state.update { it.copy(availableCashBalance = balance) }
            }
        }
        viewModelScope.launch {
            eWalletRepository.observeAllEWalletsWithSpend().collect { wallets ->
                _state.update { it.copy(availableEWallets = wallets) }
            }
        }
    }

    fun onAmountChange(input: String) {
        val sanitized = InputSanitizers.sanitizeWholeAmount(input)
        _state.update { it.copy(amountInput = sanitized, amountError = null) }
    }

    fun onTitleChange(input: String) {
        val sanitized = InputSanitizers.sanitizeExpenseTitle(input)
        _state.update { it.copy(titleInput = sanitized, titleError = null) }
    }

    fun onDateSelected(dateStartMillis: Long) {
        _state.update { it.copy(selectedDateMillis = dateStartMillis) }
    }

    fun proceedToStepTwo() {
        val current = _state.value
        val amountError = InputSanitizers.validateWholeAmount(
            input = current.amountInput,
            emptyMessage = "Price is required"
        )
        val trimmedTitle = current.titleInput.trim()
        val titleError = if (trimmedTitle.isBlank()) "Description is required" else null

        if (amountError != null || titleError != null) {
            _state.update { it.copy(amountError = amountError, titleError = titleError) }
            return
        }

        _state.update { it.copy(step = AddExpenseStep.CLASSIFY_AND_CARD) }
    }

    fun backToStepOne() {
        _state.update { it.copy(step = AddExpenseStep.DETAILS, saveError = null) }
    }

    fun onCategorySelected(category: ExpenseCategory) {
        _state.update {
            it.copy(
                selectedCategory = category,
                customCategoryInput = if (category == ExpenseCategory.OTHER) it.customCategoryInput else ""
            )
        }
    }

    fun onCustomCategoryChange(input: String) {
        _state.update { it.copy(customCategoryInput = input) }
    }

    fun onPaymentTypeSelected(type: PaymentMethodType) {
        _state.update {
            it.copy(
                selectedPaymentType = type,
                selectedCardId = null,
                selectedEWalletId = null,
                paymentMethodError = null,
                saveError = null
            )
        }
    }

    fun onCardSelected(cardId: Long?) {
        _state.update {
            it.copy(
                selectedPaymentType = if (cardId != null) PaymentMethodType.CARD else PaymentMethodType.CASH,
                selectedCardId = cardId,
                selectedEWalletId = null,
                paymentMethodError = null,
                saveError = null
            )
        }
    }

    fun onEWalletSelected(eWalletId: String?) {
        _state.update {
            it.copy(
                selectedPaymentType = if (eWalletId != null) PaymentMethodType.EWALLET else PaymentMethodType.CASH,
                selectedEWalletId = eWalletId,
                selectedCardId = null,
                paymentMethodError = null,
                saveError = null
            )
        }
    }

    fun dismissInsufficientFundsDialog() {
        _state.update { it.copy(insufficientFundsInfo = null) }
    }

    fun saveExpense(onSaved: () -> Unit) {
        val current = _state.value
        if (current.isSaving) return

        val amount = current.amountInput.toLongOrNull()?.toDouble()
        if (amount == null || amount < 1.0 || current.titleInput.trim().isBlank()) {
            _state.update { it.copy(step = AddExpenseStep.DETAILS) }
            return
        }

        if (current.selectedPaymentType == PaymentMethodType.CARD && current.selectedCardId == null) {
            _state.update { it.copy(paymentMethodError = "Select a card") }
            return
        }
        if (current.selectedPaymentType == PaymentMethodType.EWALLET && current.selectedEWalletId == null) {
            _state.update { it.copy(paymentMethodError = "Select an e-wallet") }
            return
        }

        val (paymentLabel, availableBalance) = when (current.selectedPaymentType) {
            PaymentMethodType.EWALLET -> {
                val wallet = current.availableEWallets.firstOrNull { it.eWallet.id == current.selectedEWalletId }
                val label = wallet?.let { "${it.eWallet.displayName()} balance" } ?: "e-wallet balance"
                label to (wallet?.availableBalance ?: 0.0)
            }
            PaymentMethodType.CARD -> {
                val summary = current.cardSummaries.firstOrNull { it.card.id == current.selectedCardId }
                val label = summary?.let {
                    if (it.card.isDebit) "${it.card.cardName} balance" else "${it.card.cardName} limit"
                } ?: "card limit"
                label to (summary?.remainingLimit ?: 0.0)
            }
            PaymentMethodType.CASH -> "Cash balance" to current.availableCashBalance
        }

        if (amount > availableBalance) {
            _state.update {
                it.copy(
                    insufficientFundsInfo = InsufficientFundsInfo(
                        expenseAmount = amount,
                        paymentMethodLabel = paymentLabel,
                        availableBalance = availableBalance
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, saveError = null) }
            try {
                val zone = ZoneId.systemDefault()
                val chosenDate = Instant.ofEpochMilli(current.selectedDateMillis)
                    .atZone(zone)
                    .toLocalDate()
                val expenseTimestamp = if (chosenDate == LocalDate.now(zone)) {
                    System.currentTimeMillis()
                } else {
                    chosenDate.atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()
                }

                val customLabel = if (current.selectedCategory == ExpenseCategory.OTHER) {
                    current.customCategoryInput.trim().takeIf { it.isNotEmpty() }
                } else {
                    null
                }

                expenseRepository.saveExpense(
                    ExpenseEntity(
                        title = current.titleInput.trim(),
                        amount = amount,
                        category = current.selectedCategory,
                        timestamp = expenseTimestamp,
                        cardId = current.selectedCardId,
                        eWalletId = current.selectedEWalletId,
                        customCategoryLabel = customLabel
                    )
                )

                _state.value = AddExpenseState(
                    availableCards = current.availableCards,
                    cardSummaries = current.cardSummaries,
                    availableEWallets = current.availableEWallets,
                    availableCashBalance = current.availableCashBalance
                )
                onSaved()
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        saveError = "Couldn't save this expense. Please try again."
                    )
                }
            }
        }
    }

    fun reset() {
        val current = _state.value
        _state.value = AddExpenseState(
            availableCards = current.availableCards,
            cardSummaries = current.cardSummaries,
            availableEWallets = current.availableEWallets,
            availableCashBalance = current.availableCashBalance
        )
    }

    companion object {
        fun provideFactory(
            expenseRepository: ExpenseRepository,
            cardRepository: CardRepository,
            cashRepository: CashRepository,
            eWalletRepository: EWalletRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AddExpenseViewModel::class.java)) {
                    return AddExpenseViewModel(
                        expenseRepository = expenseRepository,
                        cardRepository = cardRepository,
                        cashRepository = cashRepository,
                        eWalletRepository = eWalletRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
