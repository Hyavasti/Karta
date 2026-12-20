package com.karta.budget.ui.ewallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.repository.EWalletRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EWalletViewModel(
    private val eWalletRepository: EWalletRepository
) : ViewModel() {

    val uiState: StateFlow<EWalletUiState> = eWalletRepository.observeAllEWalletsWithSpend()
        .map { wallets ->
            EWalletUiState(
                wallets = wallets,
                totalBalance = wallets.sumOf { it.availableBalance },
                totalSpent = wallets.sumOf { it.totalSpent },
                isLoading = false
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = EWalletUiState()
        )

    fun addEWallet(provider: String, label: String?, balance: Double) {
        viewModelScope.launch {
            eWalletRepository.addEWallet(
                provider = provider,
                label = label,
                balance = balance
            )
        }
    }

    fun updateBalance(walletWithSpend: EWalletWithSpend, newBalance: Double) {
        viewModelScope.launch {
            eWalletRepository.updateDisplayedBalance(
                walletWithSpend = walletWithSpend,
                newDisplayedBalance = newBalance
            )
        }
    }

    fun deleteEWallet(eWalletId: String) {
        viewModelScope.launch {
            eWalletRepository.deleteEWallet(eWalletId)
        }
    }

    companion object {
        fun provideFactory(
            eWalletRepository: EWalletRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(EWalletViewModel::class.java)) {
                    return EWalletViewModel(eWalletRepository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
