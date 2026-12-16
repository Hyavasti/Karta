package com.karta.budget.domain.model

/**
 * Aggregated spend and transaction count for a single [ExpenseCategory].
 */
data class CategoryTotal(
    val category: ExpenseCategory,
    val totalAmount: Double,
    val transactionCount: Int
)
