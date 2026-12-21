package com.karta.budget.ui.overview

sealed interface ImpulsePaymentSelection {
    data object Cash : ImpulsePaymentSelection
    data class EWallet(val eWalletId: String) : ImpulsePaymentSelection
    data class Card(val cardId: Long, val isDebit: Boolean) : ImpulsePaymentSelection
}
