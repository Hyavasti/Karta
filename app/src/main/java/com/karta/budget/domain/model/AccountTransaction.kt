package com.karta.budget.domain.model

enum class AccountTransactionDirection {
    INFLOW,
    OUTFLOW
}

data class AccountTransaction(
    val key: String,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val direction: AccountTransactionDirection,
    val timestamp: Long,
    val category: ExpenseCategory? = null
)
