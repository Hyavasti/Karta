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

    @Query("DELETE FROM subscriptions WHERE id = :subscriptionId")
    suspend fun deleteById(subscriptionId: Long)

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAll()

    @Query("SELECT * FROM subscriptions ORDER BY nextBillingTimestamp ASC")
    fun observeAllSubscriptions(): Flow<List<SubscriptionEntity>>

    @Query(
        """
        SELECT * FROM subscriptions
        WHERE cardId = :cardId
        ORDER BY nextBillingTimestamp ASC
        """
    )
    fun observeSubscriptionsForCard(cardId: Long): Flow<List<SubscriptionEntity>>

    @Query(
        """
        SELECT * FROM subscriptions
        WHERE nextBillingTimestamp <= :untilTimestamp
        ORDER BY nextBillingTimestamp ASC
        """
    )
    fun observeUpcomingSubscriptions(untilTimestamp: Long): Flow<List<SubscriptionEntity>>

    @Query(
        """
        SELECT * FROM subscriptions
        WHERE (nextBillingTimestamp - (reminderDaysBefore * 86400000)) <= :nowMillis
            AND nextBillingTimestamp >= :nowMillis
        ORDER BY nextBillingTimestamp ASC
        """
    )
    suspend fun getSubscriptionsDueForReminder(nowMillis: Long): List<SubscriptionEntity>
}
