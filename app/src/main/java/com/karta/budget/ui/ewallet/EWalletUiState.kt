package com.karta.budget.ui.ewallet

import com.karta.budget.data.local.dao.EWalletWithSpend

data class EWalletUiState(
    val wallets: List<EWalletWithSpend> = emptyList(),
    val totalBalance: Double = 0.0,
    val totalSpent: Double = 0.0,
    val isLoading: Boolean = true
)
