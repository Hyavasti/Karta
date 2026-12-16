package com.karta.budget.domain.model

import androidx.room.Embedded
import com.karta.budget.data.local.entity.CardEntity

/**
 * Card overview projection including total recorded spend, remaining limit,
 * and count of linked recurring subscriptions.
 */
data class CardSummary(
    @Embedded
    val card: CardEntity,
    val totalSpent: Double,
    val remainingLimit: Double,
    val subscriptionCount: Int
)
