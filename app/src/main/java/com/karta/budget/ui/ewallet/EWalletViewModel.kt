package com.karta.budget.ui.ewallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.repository.EWalletRepository
import com.karta.budget.domain.model.EWalletDetail
import kotlinx.coroutines.flow.Flow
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

    fun observeEWalletDetail(eWalletId: String): Flow<EWalletDetail?> =
        eWalletRepository.observeEWalletDetail(eWalletId)

    fun addEWallet(
        provider: String,
        label: String?,
        balance: Double,
        customColorStartHex: String? = null,
        customColorEndHex: String? = null,
        useCustomColor: Boolean = false
    ) {
        viewModelScope.launch {
            eWalletRepository.addEWallet(
                provider = provider,
                label = label,
                balance = balance,
                customColorStartHex = customColorStartHex,
                customColorEndHex = customColorEndHex,
                useCustomColor = useCustomColor
            )
        }
    }

    fun updateColor(
        walletWithSpend: EWalletWithSpend,
        customColorStartHex: String?,
        customColorEndHex: String?,
        useCustomColor: Boolean
    ) {
        viewModelScope.launch {
            eWalletRepository.updateColor(
                wallet = walletWithSpend.eWallet,
                customColorStartHex = customColorStartHex,
                customColorEndHex = customColorEndHex,
                useCustomColor = useCustomColor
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

    fun updateEWalletDetails(
        walletWithSpend: EWalletWithSpend,
        provider: String,
        label: String?,
        newDisplayedBalance: Double,
        customColorStartHex: String?,
        customColorEndHex: String?,
        useCustomColor: Boolean
    ) {
        viewModelScope.launch {
            eWalletRepository.updateEWalletDetails(
                walletWithSpend = walletWithSpend,
                provider = provider,
                label = label,
                newDisplayedBalance = newDisplayedBalance,
                customColorStartHex = customColorStartHex,
                customColorEndHex = customColorEndHex,
                useCustomColor = useCustomColor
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
