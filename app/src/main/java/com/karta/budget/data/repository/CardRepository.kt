package com.karta.budget.data.repository

import com.karta.budget.data.local.dao.CardDao
import com.karta.budget.data.local.dao.ExpenseDao
import com.karta.budget.data.local.dao.SubscriptionDao
import com.karta.budget.data.local.entity.CardEntity
import com.karta.budget.domain.model.CardDetail
import com.karta.budget.domain.model.CardSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Repository coordinating card CRUD operations, limit summaries, and full card detail streams.
 */
class CardRepository(
    private val cardDao: CardDao,
    private val expenseDao: ExpenseDao,
    private val subscriptionDao: SubscriptionDao,
    private val onLocalMutation: () -> Unit = {}
) {
    fun observeAllCards(): Flow<List<CardEntity>> = cardDao.observeAllCards()

    fun observeAllCardSummaries(): Flow<List<CardSummary>> = cardDao.observeAllCardSummaries()

    fun observeCardSummary(cardId: Long): Flow<CardSummary?> = cardDao.observeCardSummary(cardId)

    /**
     * Streams the card's remaining limit summary, connected subscriptions,
     * and chronological expense history as a single reactive [CardDetail].
     */
    fun observeCardDetail(cardId: Long): Flow<CardDetail?> =
        combine(
            cardDao.observeCardSummary(cardId),
            subscriptionDao.observeSubscriptionsForCard(cardId),
            expenseDao.observeExpensesForCard(cardId)
        ) { summary, subscriptions, expenses ->
            summary?.let {
                CardDetail(
                    summary = it,
                    subscriptions = subscriptions,
                    expenses = expenses
                )
            }
        }

    suspend fun saveCard(card: CardEntity): Long {
        val id = cardDao.upsert(
            card.copy(
                updatedAt = System.currentTimeMillis(),
                isDeleted = false
            )
        )
        runCatching { onLocalMutation() }
        return id
    }

    suspend fun updateDebitDisplayedBalance(
        summary: CardSummary,
        newDisplayedBalance: Double
    ) {
        val updated = summary.card.copy(
            spendingLimit = newDisplayedBalance + summary.totalSpent,
            updatedAt = System.currentTimeMillis(),
            isDeleted = false
        )
        cardDao.upsert(updated)
        runCatching { onLocalMutation() }
    }

    suspend fun updateCardColor(
        card: CardEntity,
        customColorStartHex: String?,
        customColorEndHex: String?,
        useCustomColor: Boolean
    ) {
        val updated = card.copy(
            customColorStartHex = customColorStartHex,
            customColorEndHex = customColorEndHex,
            useCustomColor = useCustomColor,
            updatedAt = System.currentTimeMillis(),
            isDeleted = false
        )
        cardDao.upsert(updated)
        runCatching { onLocalMutation() }
    }

    suspend fun deleteCard(cardId: Long) {
        cardDao.softDeleteById(cardId, System.currentTimeMillis())
        runCatching { onLocalMutation() }
    }
}
