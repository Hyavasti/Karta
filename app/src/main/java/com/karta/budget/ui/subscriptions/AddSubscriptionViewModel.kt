package com.karta.budget.ui.subscriptions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.SubscriptionRepository
import com.karta.budget.domain.model.BillingCycle
import com.karta.budget.domain.rule.SubscriptionReminderRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AddSubscriptionViewModel(
    private val subscriptionRepository: SubscriptionRepository,
    private val cardRepository: CardRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AddSubscriptionState())
    val state: StateFlow<AddSubscriptionState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            cardRepository.observeAllCards().collect { cards ->
                _state.update { it.copy(availableCards = cards) }
            }
        }
    }

    fun onServiceNameChange(input: String) {
        _state.update { it.copy(serviceNameInput = input, serviceNameError = null) }
    }

    fun onAmountChange(input: String) {
        val sanitized = input.filter { it.isDigit() || it == '.' }
        if (sanitized.count { it == '.' } > 1) return
        _state.update { it.copy(amountInput = sanitized, amountError = null) }
    }

    fun onBillingCycleSelected(cycle: BillingCycle) {
        val customDays = _state.value.customDaysInput.toIntOrNull()
        val nextBilling = SubscriptionReminderRule.computeNextBillingTimestamp(
            fromTimestamp = System.currentTimeMillis(),
            cycle = cycle,
            customIntervalDays = customDays
        )
        _state.update {
            it.copy(
                billingCycle = cycle,
                nextBillingTimestamp = nextBilling,
                customDaysError = null
            )
        }
    }

    fun onCustomDaysChange(input: String) {
        val digits = input.filter { it.isDigit() }.take(3)
        val parsed = digits.toIntOrNull()
        val nextBilling = if (parsed != null && parsed > 0) {
            SubscriptionReminderRule.computeNextBillingTimestamp(
                fromTimestamp = System.currentTimeMillis(),
                cycle = BillingCycle.CUSTOM,
                customIntervalDays = parsed
            )
        } else {
            _state.value.nextBillingTimestamp
        }
        _state.update {
            it.copy(
                customDaysInput = digits,
                customDaysError = null,
                nextBillingTimestamp = nextBilling
            )
        }
    }

    fun onNextBillingDateSelected(millis: Long) {
        _state.update { it.copy(nextBillingTimestamp = millis) }
    }

    fun onReminderDaysSelected(days: Int) {
        _state.update { it.copy(reminderDaysBefore = days) }
    }

    fun onCardSelected(cardId: Long?) {
        _state.update { it.copy(selectedCardId = cardId) }
    }

    fun saveSubscription(onSaved: () -> Unit) {
        val current = _state.value
        if (current.isSaving) return

        val trimmedName = current.serviceNameInput.trim()
        val parsedAmount = current.amountInput.toDoubleOrNull()
        val parsedCustomDays = current.customDaysInput.toIntOrNull()

        val nameError = if (trimmedName.isBlank()) "Enter a service name" else null
        val amountError = when {
            current.amountInput.isBlank() -> "Enter a price"
            parsedAmount == null || parsedAmount <= 0.0 -> "Enter a price greater than 0"
            else -> null
        }
        val customDaysError = if (
            current.billingCycle == BillingCycle.CUSTOM &&
            (parsedCustomDays == null || parsedCustomDays <= 0)
        ) {
            "Enter days > 0"
        } else {
            null
        }

        if (nameError != null || amountError != null || customDaysError != null) {
            _state.update {
                it.copy(
                    serviceNameError = nameError,
                    amountError = amountError,
                    customDaysError = customDaysError
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, saveError = null) }
            try {
                subscriptionRepository.saveSubscription(
                    SubscriptionEntity(
                        serviceName = trimmedName,
                        amount = parsedAmount!!,
                        billingCycle = current.billingCycle,
                        nextBillingTimestamp = current.nextBillingTimestamp,
                        reminderDaysBefore = current.reminderDaysBefore,
                        cardId = current.selectedCardId,
                        customIntervalDays = if (current.billingCycle == BillingCycle.CUSTOM) {
                            parsedCustomDays
                        } else {
                            null
                        }
                    )
                )
                _state.value = AddSubscriptionState(availableCards = current.availableCards)
                onSaved()
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isSaving = false,
                        saveError = "Couldn't save this subscription. Please try again."
                    )
                }
            }
        }
    }

    fun reset() {
        val cards = _state.value.availableCards
        _state.value = AddSubscriptionState(availableCards = cards)
    }

    companion object {
        fun provideFactory(
            subscriptionRepository: SubscriptionRepository,
            cardRepository: CardRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AddSubscriptionViewModel::class.java)) {
                    return AddSubscriptionViewModel(
                        subscriptionRepository = subscriptionRepository,
                        cardRepository = cardRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
