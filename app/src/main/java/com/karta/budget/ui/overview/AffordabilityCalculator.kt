package com.karta.budget.ui.overview

import com.karta.budget.data.local.dao.EWalletWithSpend
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.ui.settings.BudgetCycleType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.max
import kotlin.math.min

data class SafeToSpendSummary(
    val safeToSpendToday: Double = 0.0,
    val liquidBalance: Double = 0.0,
    val upcomingSubscriptionsTotal: Double = 0.0,
    val daysRemaining: Int = 1,
    val nextPaydayDate: LocalDate = LocalDate.now(),
    val budgetCycleType: BudgetCycleType = BudgetCycleType.END_OF_MONTH
)

enum class AffordabilityAccountKind {
    CASH,
    EWALLET,
    DEBIT_CARD,
    CREDIT_CARD
}

data class MethodAffordability(
    val id: String,
    val label: String,
    val kind: AffordabilityAccountKind,
    val canAfford: Boolean,
    val remainingOrShortfall: Double,
    val signedRemaining: Double,
    val isCard: Boolean = false
)

data class AffordabilitySimulationResult(
    val enteredAmount: Double,
    val cashResult: MethodAffordability,
    val eWalletResults: List<MethodAffordability>,
    val cardResults: List<MethodAffordability>,
    val sortedResults: List<MethodAffordability>,
    val upcomingBillsShortfall: Double
)

/**
 * Pure calculation helper for Safe-to-Spend Today, pre-spend affordability simulation,
 * and card grace-period recommendations.
 */
object AffordabilityCalculator {

    fun roundCentavos(value: Double): Double =
        kotlin.math.round(value * 100.0) / 100.0

    fun resolveNextPaydayDate(
        today: LocalDate,
        cycleType: BudgetCycleType,
        customPaydayDay: Int?
    ): LocalDate {
        return when (cycleType) {
            BudgetCycleType.WEEKLY -> today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
            BudgetCycleType.BI_MONTHLY -> {
                if (today.dayOfMonth <= 15) {
                    today.withDayOfMonth(15)
                } else {
                    today.withDayOfMonth(today.lengthOfMonth())
                }
            }
            BudgetCycleType.END_OF_MONTH -> today.withDayOfMonth(today.lengthOfMonth())
            BudgetCycleType.CUSTOM_DAY -> {
                val targetDay = customPaydayDay?.takeIf { it in 1..31 }
                    ?: return today.withDayOfMonth(today.lengthOfMonth())
                val clampedCurrentMonth = min(targetDay, today.lengthOfMonth())
                if (today.dayOfMonth <= clampedCurrentMonth) {
                    today.withDayOfMonth(clampedCurrentMonth)
                } else {
                    val nextMonth = today.plusMonths(1)
                    nextMonth.withDayOfMonth(min(targetDay, nextMonth.lengthOfMonth()))
                }
            }
        }
    }

    fun calculateSafeToSpend(
        availableCash: Double,
        eWallets: List<EWalletWithSpend>,
        cards: List<CardSummary> = emptyList(),
        subscriptions: List<SubscriptionEntity>,
        cycleType: BudgetCycleType,
        customPaydayDay: Int?,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SafeToSpendSummary {
        val nextPayday = resolveNextPaydayDate(today, cycleType, customPaydayDay)
        val totalDebitCardBalances = cards
            .filter { it.card.isDebit }
            .sumOf { it.remainingLimit.coerceAtLeast(0.0) }
        val liquidBalance = max(0.0, availableCash) +
            eWallets.sumOf { it.availableBalance.coerceAtLeast(0.0) } +
            totalDebitCardBalances

        val upcomingSubs = subscriptions
            .filter { !it.isDeleted }
            .filter { sub ->
                val billingDate = Instant.ofEpochMilli(sub.nextBillingTimestamp)
                    .atZone(zoneId)
                    .toLocalDate()
                !billingDate.isBefore(today) && !billingDate.isAfter(nextPayday)
            }
            .sumOf { it.amount }

        val daysRemaining = max(1, ChronoUnit.DAYS.between(today, nextPayday).toInt())
        val roundedLiquid = roundCentavos(liquidBalance)
        val roundedSubs = roundCentavos(upcomingSubs)
        val safeToSpend = roundCentavos(max(0.0, (roundedLiquid - roundedSubs) / daysRemaining))

        return SafeToSpendSummary(
            safeToSpendToday = safeToSpend,
            liquidBalance = roundedLiquid,
            upcomingSubscriptionsTotal = roundedSubs,
            daysRemaining = daysRemaining,
            nextPaydayDate = nextPayday,
            budgetCycleType = cycleType
        )
    }

    fun simulateAffordability(
        amount: Double,
        availableCash: Double,
        eWallets: List<EWalletWithSpend>,
        cards: List<CardSummary>,
        upcomingSubscriptionsTotal: Double
    ): AffordabilitySimulationResult {
        val safeCash = max(0.0, availableCash)
        val cashAfter = safeCash - amount
        val cashResult = MethodAffordability(
            id = "cash",
            label = "Cash",
            kind = AffordabilityAccountKind.CASH,
            canAfford = cashAfter >= 0.0,
            remainingOrShortfall = kotlin.math.abs(cashAfter),
            signedRemaining = cashAfter
        )

        val eWalletResults = eWallets.map { wallet ->
            val after = wallet.availableBalance.coerceAtLeast(0.0) - amount
            MethodAffordability(
                id = "ewallet_${wallet.eWallet.id}",
                label = wallet.eWallet.displayName(),
                kind = AffordabilityAccountKind.EWALLET,
                canAfford = after >= 0.0,
                remainingOrShortfall = kotlin.math.abs(after),
                signedRemaining = after
            )
        }

        val cardResults = cards.map { summary ->
            val after = summary.remainingLimit.coerceAtLeast(0.0) - amount
            MethodAffordability(
                id = "card_${summary.card.id}",
                label = "${summary.card.cardName} • ${summary.card.lastFourDigits}",
                kind = if (summary.card.isDebit) {
                    AffordabilityAccountKind.DEBIT_CARD
                } else {
                    AffordabilityAccountKind.CREDIT_CARD
                },
                canAfford = after >= 0.0,
                remainingOrShortfall = kotlin.math.abs(after),
                signedRemaining = after,
                isCard = !summary.card.isDebit
            )
        }

        val allMethods = listOf(cashResult) + eWalletResults + cardResults
        val sortedResults = allMethods.sortedWith(
            compareBy<MethodAffordability>(
                { item ->
                    if (!item.canAfford) {
                        4
                    } else {
                        when (item.kind) {
                            AffordabilityAccountKind.CASH -> 0
                            AffordabilityAccountKind.EWALLET -> 1
                            AffordabilityAccountKind.DEBIT_CARD -> 2
                            AffordabilityAccountKind.CREDIT_CARD -> 3
                        }
                    }
                },
                { item -> -item.signedRemaining },
                { item -> item.label.lowercase() }
            )
        )

        val totalDebitCardBalances = cards
            .filter { it.card.isDebit }
            .sumOf { it.remainingLimit.coerceAtLeast(0.0) }
        val totalLiquid = safeCash +
            eWallets.sumOf { it.availableBalance.coerceAtLeast(0.0) } +
            totalDebitCardBalances
        val liquidAfterSpend = totalLiquid - amount
        val upcomingBillsShortfall = if (amount > 0.0 && upcomingSubscriptionsTotal > 0.0 && liquidAfterSpend < upcomingSubscriptionsTotal) {
            upcomingSubscriptionsTotal - liquidAfterSpend
        } else {
            0.0
        }

        return AffordabilitySimulationResult(
            enteredAmount = amount,
            cashResult = cashResult,
            eWalletResults = eWalletResults,
            cardResults = cardResults,
            sortedResults = sortedResults,
            upcomingBillsShortfall = upcomingBillsShortfall
        )
    }

    fun findBestCardToday(
        cards: List<CardSummary>,
        today: LocalDate = LocalDate.now()
    ): CardSummary? {
        return cards
            .filter { !it.card.isDebit && it.card.cutOffDay != null && it.card.cutOffDay in 1..31 && it.remainingLimit > 0.0 }
            .minByOrNull { summary ->
                val cutOff = summary.card.cutOffDay!!
                val clampedCurrent = min(cutOff, today.lengthOfMonth())
                val lastCutOffDate = if (today.dayOfMonth >= clampedCurrent) {
                    today.withDayOfMonth(clampedCurrent)
                } else {
                    val prevMonth = today.minusMonths(1)
                    prevMonth.withDayOfMonth(min(cutOff, prevMonth.lengthOfMonth()))
                }
                ChronoUnit.DAYS.between(lastCutOffDate, today)
            }
    }
}
