package com.karta.budget.domain.rule

/**
 * Threshold levels for card spending limit usage.
 */
enum class CardThresholdLevel {
    HEALTHY,
    WARNING,
    CRITICAL,
    OVER_LIMIT
}
