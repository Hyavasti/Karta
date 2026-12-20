package com.karta.budget.ui.subscriptions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.data.repository.CardRepository
import com.karta.budget.data.repository.EWalletRepository
import com.karta.budget.data.repository.SubscriptionRepository
import com.karta.budget.domain.model.BillingCycle
import com.karta.budget.domain.rule.SubscriptionReminderRule
import com.karta.budget.domain.validation.InputSanitizers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

class AddSubscriptionViewModel(
    private val subscriptionRepository: SubscriptionRepository,
    private val cardRepository: CardRepository,
    private val eWalletRepository: EWalletRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AddSubscriptionState())
    val state: StateFlow<AddSubscriptionState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            cardRepository.observeAllCards().collect { cards ->
                _state.update { it.copy(availableCards = cards) }
            }
        }
        viewModelScope.launch {
            eWalletRepository.observeAllEWallets().collect { wallets ->
                _state.update { it.copy(availableEWallets = wallets) }
            }
        }
    }

    fun onServiceNameChange(input: String) {
        val sanitized = InputSanitizers.sanitizeLettersOnly(
            input = input,
            maxLength = InputSanitizers.MAX_SERVICE_NAME_LENGTH
        )
        _state.update { it.copy(serviceNameInput = sanitized, serviceNameError = null) }
    }

    fun onAmountChange(input: String) {
        val sanitized = InputSanitizers.sanitizeDecimalAmount(input)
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
        val sanitized = InputSanitizers.sanitizeCustomDays(input)
        val parsed = sanitized.toIntOrNull()
        val zone = ZoneId.systemDefault()
        val nextBilling = if (parsed != null && parsed in InputSanitizers.MIN_CUSTOM_DAYS..InputSanitizers.MAX_CUSTOM_DAYS) {
            LocalDate.now(zone)
                .plusDays(parsed.toLong())
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()
        } else {
            _state.value.nextBillingTimestamp
        }
        _state.update {
            it.copy(
                customDaysInput = sanitized,
                customDaysError = null,
                nextBillingTimestamp = nextBilling
            )
        }
    }

    fun onNextBillingDateSelected(millis: Long) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

        if (_state.value.billingCycle == BillingCycle.CUSTOM) {
            val rawDays = ChronoUnit.DAYS.between(today, selectedDate).toInt()
            val clampedDays = rawDays.coerceIn(InputSanitizers.MIN_CUSTOM_DAYS, InputSanitizers.MAX_CUSTOM_DAYS)
            val syncedMillis = today.plusDays(clampedDays.toLong())
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()
            _state.update {
                it.copy(
                    customDaysInput = clampedDays.toString(),
                    customDaysError = null,
                    nextBillingTimestamp = syncedMillis
                )
            }
        } else {
            val safeDate = if (selectedDate.isBefore(today)) today else selectedDate
            val localMillis = safeDate.atStartOfDay(zone).toInstant().toEpochMilli()
            _state.update { it.copy(nextBillingTimestamp = localMillis) }
        }
    }

    fun onReminderDaysSelected(days: Int) {
        _state.update { it.copy(reminderDaysBefore = days) }
    }

    fun onCardSelected(cardId: Long?) {
        _state.update { it.copy(selectedCardId = cardId, selectedEWalletId = null) }
    }

    fun onEWalletSelected(eWalletId: String?) {
        _state.update { it.copy(selectedEWalletId = eWalletId, selectedCardId = null) }
    }

    fun saveSubscription(onSaved: () -> Unit) {
        val current = _state.value
        if (current.isSaving) return

        val trimmedName = current.serviceNameInput.trim()
        val parsedCustomDays = current.customDaysInput.toIntOrNull()

        val nameError = if (trimmedName.isBlank()) "Service name is required" else null
        val amountError = InputSanitizers.validateDecimalAmount(
            input = current.amountInput,
            emptyMessage = "Price is required"
        )
        val customDaysError = if (
            current.billingCycle == BillingCycle.CUSTOM &&
            (parsedCustomDays == null || parsedCustomDays !in InputSanitizers.MIN_CUSTOM_DAYS..InputSanitizers.MAX_CUSTOM_DAYS)
        ) {
            "Enter days between ${InputSanitizers.MIN_CUSTOM_DAYS} and ${InputSanitizers.MAX_CUSTOM_DAYS}"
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
                        amount = current.amountInput.toDouble(),
                        billingCycle = current.billingCycle,
                        nextBillingTimestamp = current.nextBillingTimestamp,
                        reminderDaysBefore = current.reminderDaysBefore,
                        cardId = current.selectedCardId,
                        eWalletId = current.selectedEWalletId,
                        customIntervalDays = if (current.billingCycle == BillingCycle.CUSTOM) {
                            parsedCustomDays
                        } else {
                            null
                        }
                    )
                )
                _state.value = AddSubscriptionState(
                    availableCards = current.availableCards,
                    availableEWallets = current.availableEWallets
                )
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
        val current = _state.value
        _state.value = AddSubscriptionState(
            availableCards = current.availableCards,
            availableEWallets = current.availableEWallets
        )
    }

    companion object {
        fun provideFactory(
            subscriptionRepository: SubscriptionRepository,
            cardRepository: CardRepository,
            eWalletRepository: EWalletRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AddSubscriptionViewModel::class.java)) {
                    return AddSubscriptionViewModel(
                        subscriptionRepository = subscriptionRepository,
                        cardRepository = cardRepository,
                        eWalletRepository = eWalletRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
