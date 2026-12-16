package com.karta.budget

import com.karta.budget.domain.rule.CardLimitEvaluator
import com.karta.budget.domain.rule.CardThresholdLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class CardLimitEvaluatorTest {

    @Test
    fun `evaluate returns healthy when spend is below 75 percent`() {
        val result = CardLimitEvaluator.evaluate(spendingLimit = 1000.0, totalSpent = 749.99)

        assertEquals(250.01, result.remainingLimit, 0.001)
        assertEquals(0.74999f, result.usageRatio, 0.0001f)
        assertEquals(CardThresholdLevel.HEALTHY, result.level)
    }

    @Test
    fun `evaluate returns warning at exact 75 percent threshold`() {
        val result = CardLimitEvaluator.evaluate(spendingLimit = 1000.0, totalSpent = 750.0)

        assertEquals(250.0, result.remainingLimit, 0.001)
        assertEquals(0.75f, result.usageRatio, 0.0001f)
        assertEquals(CardThresholdLevel.WARNING, result.level)
    }

    @Test
    fun `evaluate returns critical at exact 90 percent threshold`() {
        val result = CardLimitEvaluator.evaluate(spendingLimit = 1000.0, totalSpent = 900.0)

        assertEquals(100.0, result.remainingLimit, 0.001)
        assertEquals(0.90f, result.usageRatio, 0.0001f)
        assertEquals(CardThresholdLevel.CRITICAL, result.level)
    }

    @Test
    fun `evaluate returns over limit and clamps ratio when spend exceeds limit`() {
        val result = CardLimitEvaluator.evaluate(spendingLimit = 500.0, totalSpent = 625.0)

        assertEquals(-125.0, result.remainingLimit, 0.001)
        assertEquals(1.0f, result.usageRatio, 0.0001f)
        assertEquals(CardThresholdLevel.OVER_LIMIT, result.level)
    }
}
