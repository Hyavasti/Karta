package com.karta.budget.domain.rule

/**
 * Result of evaluating a card's remaining limit and threshold status.
 */
data class CardLimitEvaluation(
    val remainingLimit: Double,
    val usageRatio: Float,
    val level: CardThresholdLevel
)

/**
 * Evaluates card remaining balance and low-balance warning/critical thresholds (75% / 90%).
 */
object CardLimitEvaluator {

    private const val WARNING_THRESHOLD_PERCENT = 75.0
    private const val CRITICAL_THRESHOLD_PERCENT = 90.0

    fun evaluate(spendingLimit: Double, totalSpent: Double): CardLimitEvaluation {
        val safeLimit = spendingLimit.coerceAtLeast(0.01)
        val remaining = spendingLimit - totalSpent
        val usageRatio = (totalSpent / safeLimit).toFloat().coerceIn(0f, 1f)
        val rawPercent = (totalSpent / safeLimit) * 100.0

        val level = when {
            remaining < 0.0 -> CardThresholdLevel.OVER_LIMIT
            rawPercent >= CRITICAL_THRESHOLD_PERCENT -> CardThresholdLevel.CRITICAL
            rawPercent >= WARNING_THRESHOLD_PERCENT -> CardThresholdLevel.WARNING
            else -> CardThresholdLevel.HEALTHY
        }

        return CardLimitEvaluation(
            remainingLimit = remaining,
            usageRatio = usageRatio,
            level = level
        )
    }
}
