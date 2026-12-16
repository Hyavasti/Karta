package com.karta.budget.domain.model

/**
 * Recurring billing cadence for tracked subscriptions.
 */
enum class BillingCycle(val displayName: String, val approximateDays: Int) {
    WEEKLY("Weekly", 7),
    MONTHLY("Monthly", 30),
    QUARTERLY("Quarterly", 90),
    YEARLY("Yearly", 365),
    CUSTOM("Custom", 30)
}
