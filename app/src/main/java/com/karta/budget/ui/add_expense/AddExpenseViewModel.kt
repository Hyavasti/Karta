package com.karta.budget.ui.add_expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.CashRepository
import com.karta.budget.data.repository.ExpenseRepository
import com.karta.budget.domain.model.ExpenseCategory
import com.karta.budget.domain.validation.InputSanitizers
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
    private val cashRepository: CashRepository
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
            emptyMessage = "Enter an amount"
        )
        val trimmedTitle = current.titleInput.trim()
        val titleError = if (trimmedTitle.isBlank()) "Enter what this expense was for" else null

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

    fun onCardSelected(cardId: Long?) {
        _state.update { it.copy(selectedCardId = cardId, saveError = null) }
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

        val selectedCardId = current.selectedCardId
        val (paymentLabel, availableBalance) = if (selectedCardId == null) {
            "Cash balance" to current.availableCashBalance
        } else {
            val summary = current.cardSummaries.firstOrNull { it.card.id == selectedCardId }
            val label = summary?.let { "${it.card.cardName} limit" } ?: "card limit"
            label to (summary?.remainingLimit ?: 0.0)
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
                        customCategoryLabel = customLabel
                    )
                )

                _state.value = AddExpenseState(
                    availableCards = current.availableCards,
                    cardSummaries = current.cardSummaries,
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
            availableCashBalance = current.availableCashBalance
        )
    }

    companion object {
        fun provideFactory(
            expenseRepository: ExpenseRepository,
            cardRepository: CardRepository,
            cashRepository: CashRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AddExpenseViewModel::class.java)) {
                    return AddExpenseViewModel(
                        expenseRepository = expenseRepository,
                        cardRepository = cardRepository,
                        cashRepository = cashRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
