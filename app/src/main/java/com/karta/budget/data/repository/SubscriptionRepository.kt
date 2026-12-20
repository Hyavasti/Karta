package com.karta.budget.data.repository

import com.karta.budget.data.local.dao.SubscriptionDao
import com.karta.budget.data.local.entity.SubscriptionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repository for managing recurring subscriptions and reminder lookups.
 */
class SubscriptionRepository(
    private val subscriptionDao: SubscriptionDao,
    private val onLocalMutation: () -> Unit = {}
) {
    fun observeAllSubscriptions(): Flow<List<SubscriptionEntity>> =
        subscriptionDao.observeAllSubscriptions()

    fun observeSubscriptionsForCard(cardId: Long): Flow<List<SubscriptionEntity>> =
        subscriptionDao.observeSubscriptionsForCard(cardId)

    fun observeUpcomingSubscriptions(untilTimestamp: Long): Flow<List<SubscriptionEntity>> =
        subscriptionDao.observeUpcomingSubscriptions(untilTimestamp)

    suspend fun getSubscriptionsDueForReminder(
        nowMillis: Long = System.currentTimeMillis()
    ): List<SubscriptionEntity> =
        subscriptionDao.getSubscriptionsDueForReminder(nowMillis)

    suspend fun saveSubscription(subscription: SubscriptionEntity): Long {
        val id = subscriptionDao.upsert(
            subscription.copy(
                updatedAt = System.currentTimeMillis(),
                isDeleted = false
            )
        )
        runCatching { onLocalMutation() }
        return id
    }

    suspend fun deleteSubscription(subscriptionId: Long) {
        subscriptionDao.softDeleteById(subscriptionId, System.currentTimeMillis())
        runCatching { onLocalMutation() }
    }
}
