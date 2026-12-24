package com.karta.budget.domain.model

import com.karta.budget.data.local.entity.ExpenseEntity
import com.karta.budget.data.local.entity.SubscriptionEntity

/**
 * Full card detail state combining limit summary, connected subscriptions,
 * and chronological expense history.
 */
data class CardDetail(
    val summary: CardSummary,
    val subscriptions: List<SubscriptionEntity>,
    val expenses: List<ExpenseEntity>,
    val transactions: List<AccountTransaction> = emptyList()
)
