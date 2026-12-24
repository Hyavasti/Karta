package com.karta.budget.domain.model

import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.SubscriptionEntity

/**
 * Full E-Wallet detail projection including live available balance, connected subscriptions,
 * and expense history.
 */
data class EWalletDetail(
    val walletWithSpend: EWalletWithSpend,
    val subscriptions: List<SubscriptionEntity>,
    val expenses: List<ExpenseEntity>,
    val transactions: List<AccountTransaction> = emptyList()
)
