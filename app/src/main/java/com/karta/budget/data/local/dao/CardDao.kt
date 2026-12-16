package com.karta.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.karta.budget.data.local.entity.CardEntity
import com.karta.budget.domain.model.CardSummary
import kotlinx.coroutines.flow.Flow

/**
 * Reactive data access object for [CardEntity] and aggregated [CardSummary] projections.
 */
@Dao
interface CardDao {

    @Upsert
    suspend fun upsert(card: CardEntity): Long

    @Delete
    suspend fun delete(card: CardEntity)

    @Query("DELETE FROM cards WHERE id = :cardId")
    suspend fun deleteById(cardId: Long)

    @Query("DELETE FROM cards")
    suspend fun deleteAll()

    @Query("SELECT * FROM cards ORDER BY cardName ASC")
    fun observeAllCards(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE id = :cardId")
    fun observeCardById(cardId: Long): Flow<CardEntity?>

    @Query(
        """
        SELECT c.*,
            COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.cardId = c.id), 0.0) AS totalSpent,
            (c.spendingLimit - COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.cardId = c.id), 0.0)) AS remainingLimit,
            (SELECT COUNT(*) FROM subscriptions s WHERE s.cardId = c.id) AS subscriptionCount
        FROM cards c
        WHERE c.id = :cardId
        """
    )
    fun observeCardSummary(cardId: Long): Flow<CardSummary?>

    @Query(
        """
        SELECT c.*,
            COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.cardId = c.id), 0.0) AS totalSpent,
            (c.spendingLimit - COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.cardId = c.id), 0.0)) AS remainingLimit,
            (SELECT COUNT(*) FROM subscriptions s WHERE s.cardId = c.id) AS subscriptionCount
        FROM cards c
        ORDER BY c.cardName ASC
        """
    )
    fun observeAllCardSummaries(): Flow<List<CardSummary>>
}
