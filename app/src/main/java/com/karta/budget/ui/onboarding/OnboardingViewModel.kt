package com.karta.budget.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.repository.CashRepository
import com.karta.budget.data.repository.EWalletRepository
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.settings.BudgetCycleType
import com.karta.budget.ui.settings.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OnboardingViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val cashRepository: CashRepository,
    private val eWalletRepository: EWalletRepository
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    fun goToStep(step: Int) {
        _state.update { it.copy(currentStep = step.coerceIn(0, 3)) }
    }

    fun resetForReplay() {
        _state.value = OnboardingUiState(currentStep = 0)
    }

    fun selectBudgetCycle(cycleType: BudgetCycleType) {
        _state.update { it.copy(budgetCycleType = cycleType) }
    }

    fun onCustomPaydayDayChange(input: String) {
        val digits = input.filter { it.isDigit() }.take(2)
        val clamped = digits.toIntOrNull()?.coerceIn(1, 31)?.toString() ?: ""
        _state.update { it.copy(customPaydayDayInput = if (digits.isEmpty()) "" else clamped) }
    }

    fun onStartingCashChange(input: String) {
        _state.update { it.copy(startingCashInput = InputSanitizers.sanitizeDecimalAmount(input)) }
    }

    fun toggleQuickWallet(provider: String) {
        _state.update { current ->
            current.copy(
                quickWallets = current.quickWallets.map { wallet ->
                    if (wallet.provider == provider) {
                        wallet.copy(enabled = !wallet.enabled)
                    } else {
                        wallet
                    }
                }
            )
        }
    }

    fun onQuickWalletBalanceChange(provider: String, input: String) {
        val sanitized = InputSanitizers.sanitizeDecimalAmount(input)
        _state.update { current ->
            current.copy(
                quickWallets = current.quickWallets.map { wallet ->
                    if (wallet.provider == provider) {
                        wallet.copy(balanceInput = sanitized)
                    } else {
                        wallet
                    }
                }
            )
        }
    }

    fun saveQuickSetupAndNext() {
        val current = _state.value
        if (current.isSaving) return
        _state.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val customDay = current.customPaydayDayInput.toIntOrNull()?.coerceIn(1, 31)
            preferencesRepository.setBudgetCycle(
                cycleType = current.budgetCycleType,
                customDay = if (current.budgetCycleType == BudgetCycleType.CUSTOM_DAY) {
                    customDay ?: 15
                } else {
                    null
                }
            )

            val startingCash = current.startingCashInput.toDoubleOrNull() ?: 0.0
            if (startingCash > 0.0) {
                cashRepository.addCashEntry(
                    amount = startingCash,
                    source = "Starting Cash"
                )
            }

            current.quickWallets
                .filter { it.enabled }
                .forEach { wallet ->
                    val balance = (wallet.balanceInput.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    eWalletRepository.addEWallet(
                        provider = wallet.provider,
                        label = null,
                        balance = balance
                    )
                }

            _state.update { it.copy(isSaving = false, currentStep = 2) }
        }
    }

    fun enableSmartCapture() {
        viewModelScope.launch {
            preferencesRepository.setSmartCaptureEnabled(true)
            _state.update { it.copy(smartCaptureEnabled = true) }
        }
    }

    fun skipSetup(onFinished: () -> Unit) {
        completeOnboarding(onFinished)
    }

    fun completeOnboarding(onFinished: () -> Unit) {
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            preferencesRepository.setHasCompletedOnboarding(true)
            _state.update { it.copy(isSaving = false) }
            onFinished()
        }
    }

    companion object {
        fun provideFactory(
            preferencesRepository: UserPreferencesRepository,
            cashRepository: CashRepository,
            eWalletRepository: EWalletRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(OnboardingViewModel::class.java)) {
                    return OnboardingViewModel(
                        preferencesRepository = preferencesRepository,
                        cashRepository = cashRepository,
                        eWalletRepository = eWalletRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
