package com.karta.budget.domain

import com.karta.budget.ui.overview.AffordabilityCalculator

data class SplitRepaymentEvaluation(
    val appliedAmount: Double,
    val newRemainingBalance: Double,
    val isFullyPaid: Boolean
)

object SplitRepaymentCalculator {

    fun validatePartialAmount(
        input: String,
        remainingBalance: Double
    ): String? {
        if (input.isBlank()) return "Enter payment amount"
        val parsed = input.toDoubleOrNull() ?: return "Enter a valid amount"
        if (parsed < 1.0) return "Amount must be at least 1"
        if (parsed > remainingBalance + 0.001) return "Amount cannot exceed remaining balance"
        return null
    }

    fun evaluateRepayment(
        paidAmount: Double,
        remainingBalance: Double
    ): SplitRepaymentEvaluation {
        val roundedPaid = AffordabilityCalculator.roundCentavos(paidAmount.coerceAtLeast(0.0))
        val roundedRemaining = AffordabilityCalculator.roundCentavos(remainingBalance.coerceAtLeast(0.0))
        val isFull = roundedPaid >= roundedRemaining - 0.009
        val applied = if (isFull) roundedRemaining else roundedPaid
        val nextRemaining = if (isFull) 0.0 else AffordabilityCalculator.roundCentavos(roundedRemaining - applied)
        return SplitRepaymentEvaluation(
            appliedAmount = applied,
            newRemainingBalance = nextRemaining,
            isFullyPaid = isFull
        )
    }
}
