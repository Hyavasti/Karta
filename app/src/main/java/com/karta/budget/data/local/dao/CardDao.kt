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

    @Query("UPDATE cards SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :cardId")
    suspend fun softDeleteById(cardId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM cards WHERE id = :cardId")
    suspend fun deleteById(cardId: Long)

    @Query("DELETE FROM cards")
    suspend fun deleteAll()

    @Query("SELECT * FROM cards")
    suspend fun getAllForSync(): List<CardEntity>

    @Query("SELECT * FROM cards WHERE id = :cardId LIMIT 1")
    suspend fun getById(cardId: Long): CardEntity?

    @Query("SELECT * FROM cards WHERE isDeleted = 0 ORDER BY cardName ASC")
    fun observeAllCards(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE id = :cardId AND isDeleted = 0")
    fun observeCardById(cardId: Long): Flow<CardEntity?>

    @Query(
        """
        SELECT c.*,
            COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.cardId = c.id AND e.isDeleted = 0), 0.0) AS totalSpent,
            (c.spendingLimit - COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.cardId = c.id AND e.isDeleted = 0), 0.0)) AS remainingLimit,
            (SELECT COUNT(*) FROM subscriptions s WHERE s.cardId = c.id AND s.isDeleted = 0) AS subscriptionCount
        FROM cards c
        WHERE c.id = :cardId AND c.isDeleted = 0
        """
    )
    fun observeCardSummary(cardId: Long): Flow<CardSummary?>

    @Query(
        """
        SELECT c.*,
            COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.cardId = c.id AND e.isDeleted = 0), 0.0) AS totalSpent,
            (c.spendingLimit - COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.cardId = c.id AND e.isDeleted = 0), 0.0)) AS remainingLimit,
            (SELECT COUNT(*) FROM subscriptions s WHERE s.cardId = c.id AND s.isDeleted = 0) AS subscriptionCount
        FROM cards c
        WHERE c.isDeleted = 0
        ORDER BY c.cardName ASC
        """
    )
    fun observeAllCardSummaries(): Flow<List<CardSummary>>
}
