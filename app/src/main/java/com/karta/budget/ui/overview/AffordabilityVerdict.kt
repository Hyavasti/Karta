package com.karta.budget.ui.overview

import com.karta.budget.domain.model.CardSummary
import kotlin.math.max

enum class AffordabilityVerdictLevel {
    SAFE,
    TIGHT,
    NOT_RIGHT_NOW
}

data class AffordabilityVerdictEvaluation(
    val level: AffordabilityVerdictLevel,
    val title: String,
    val currentSafeToSpend: Double,
    val afterSafeToSpend: Double,
    val daysRemaining: Int,
    val shortfallAmount: Double,
    val creditCardDueDay: Int?,
    val isCreditSelected: Boolean,
    val upcomingBillsShortfall: Double
)

object AffordabilityVerdictEvaluator {

    fun evaluateForWallet(
        amount: Double,
        selectedWallet: MethodAffordability,
        simulation: AffordabilitySimulationResult,
        safeToSpend: SafeToSpendSummary,
        cards: List<CardSummary>
    ): AffordabilityVerdictEvaluation {
        val days = max(1, safeToSpend.daysRemaining)
        val currentDaily = safeToSpend.safeToSpendToday
        val isCreditSelected = selectedWallet.kind == AffordabilityAccountKind.CREDIT_CARD
        val afterDaily = if (isCreditSelected) {
            currentDaily
        } else {
            max(
                0.0,
                (safeToSpend.liquidBalance - safeToSpend.upcomingSubscriptionsTotal - amount) / days
            )
        }
        val subscriptionsSafe = simulation.upcomingBillsShortfall <= 0.0

        val creditDueDay = if (isCreditSelected) {
            val cardId = selectedWallet.id.removePrefix("card_").toLongOrNull()
            cards.firstOrNull { it.card.id == cardId }?.card?.dueDay
        } else {
            null
        }

        val dailyDropRatio = if (currentDaily > 0.0 && !isCreditSelected) {
            (currentDaily - afterDaily) / currentDaily
        } else {
            0.0
        }

        val level = when {
            !selectedWallet.canAfford -> AffordabilityVerdictLevel.NOT_RIGHT_NOW
            !subscriptionsSafe || (!isCreditSelected && (dailyDropRatio > 0.50 || afterDaily < 100.0)) ->
                AffordabilityVerdictLevel.TIGHT
            else -> AffordabilityVerdictLevel.SAFE
        }

        val title = when (level) {
            AffordabilityVerdictLevel.SAFE -> "Safe to Buy"
            AffordabilityVerdictLevel.TIGHT -> "Tight"
            AffordabilityVerdictLevel.NOT_RIGHT_NOW -> "Short"
        }

        return AffordabilityVerdictEvaluation(
            level = level,
            title = title,
            currentSafeToSpend = currentDaily,
            afterSafeToSpend = afterDaily,
            daysRemaining = days,
            shortfallAmount = if (!selectedWallet.canAfford) selectedWallet.remainingOrShortfall else 0.0,
            creditCardDueDay = creditDueDay,
            isCreditSelected = isCreditSelected,
            upcomingBillsShortfall = simulation.upcomingBillsShortfall
        )
    }
}
