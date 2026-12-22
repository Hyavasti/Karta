package com.karta.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.karta.budget.data.local.entity.SubscriptionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Reactive data access object for recurring [SubscriptionEntity] records.
 */
@Dao
interface SubscriptionDao {

    @Upsert
    suspend fun upsert(subscription: SubscriptionEntity): Long

    @Delete
    suspend fun delete(subscription: SubscriptionEntity)

    @Query("UPDATE subscriptions SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :subscriptionId")
    suspend fun softDeleteById(subscriptionId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM subscriptions WHERE id = :subscriptionId")
    suspend fun deleteById(subscriptionId: Long)

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAll()

    @Query("SELECT * FROM subscriptions")
    suspend fun getAllForSync(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE id = :subscriptionId LIMIT 1")
    suspend fun getById(subscriptionId: Long): SubscriptionEntity?

    @Query("SELECT * FROM subscriptions WHERE isDeleted = 0 ORDER BY nextBillingTimestamp ASC")
    fun observeAllSubscriptions(): Flow<List<SubscriptionEntity>>

    @Query(
        """
        SELECT * FROM subscriptions
        WHERE isDeleted = 0 AND cardId = :cardId
        ORDER BY nextBillingTimestamp ASC
        """
    )
    fun observeSubscriptionsForCard(cardId: Long): Flow<List<SubscriptionEntity>>

    @Query(
        """
        SELECT * FROM subscriptions
        WHERE isDeleted = 0 AND eWalletId = :eWalletId
        ORDER BY nextBillingTimestamp ASC
        """
    )
    fun observeSubscriptionsForEWallet(eWalletId: String): Flow<List<SubscriptionEntity>>

    @Query(
        """
        SELECT * FROM subscriptions
        WHERE isDeleted = 0 AND nextBillingTimestamp <= :untilTimestamp
        ORDER BY nextBillingTimestamp ASC
        """
    )
    fun observeUpcomingSubscriptions(untilTimestamp: Long): Flow<List<SubscriptionEntity>>

    @Query(
        """
        SELECT * FROM subscriptions
        WHERE isDeleted = 0
            AND (nextBillingTimestamp - (reminderDaysBefore * 86400000)) <= :nowMillis
            AND nextBillingTimestamp >= :nowMillis
        ORDER BY nextBillingTimestamp ASC
        """
    )
    suspend fun getSubscriptionsDueForReminder(nowMillis: Long): List<SubscriptionEntity>
}
