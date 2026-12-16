package com.karta.budget.domain.model

/**
 * Expense categories supported across Karta transactions and breakdowns.
 */
enum class ExpenseCategory(val displayName: String) {
    FOOD("Food & Dining"),
    GROCERIES("Groceries"),
    TRANSPORT("Transport"),
    UTILITIES("Utilities"),
    SUBSCRIPTIONS("Subscriptions"),
    ENTERTAINMENT("Entertainment"),
    HEALTH("Health"),
    SHOPPING("Shopping"),
    OTHER("Other")
}
