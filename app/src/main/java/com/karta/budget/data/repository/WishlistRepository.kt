package com.karta.budget.data.repository

import android.content.Context
import com.karta.budget.data.local.dao.WishlistDao
import com.karta.budget.data.local.entity.WishlistEntity
import com.karta.budget.domain.worker.ReminderScheduler
import kotlinx.coroutines.flow.Flow

/**
 * Repository for the 24-hour impulse cooling wishlist and "Saved by Waiting" tracker.
 */
class WishlistRepository(
    private val context: Context,
    private val wishlistDao: WishlistDao,
    private val onLocalMutation: () -> Unit = {}
) {
    fun observeAllItems(): Flow<List<WishlistEntity>> =
        wishlistDao.observeAllItems()

    fun observeSavedByWaitingTotal(): Flow<Double> =
        wishlistDao.observeSavedByWaitingTotal()

    suspend fun addCoolingItem(
        itemName: String,
        price: Double,
        category: String,
        reasonTag: String? = null
    ): WishlistEntity {
        val now = System.currentTimeMillis()
        val item = WishlistEntity(
            itemName = itemName.trim(),
            price = price,
            category = category,
            status = WishlistEntity.STATUS_COOLING,
            unlockAt = now + WishlistEntity.COOLING_DURATION_MILLIS,
            reasonTag = reasonTag?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = now,
            updatedAt = now,
            isDeleted = false
        )
        wishlistDao.upsert(item)
        runCatching {
            ReminderScheduler.scheduleImpulseReminder(
                context = context,
                itemId = item.id,
                itemName = item.itemName,
                price = item.price,
                delayMillis = WishlistEntity.COOLING_DURATION_MILLIS
            )
        }
        runCatching { onLocalMutation() }
        return item
    }

    suspend fun markSkipped(item: WishlistEntity) {
        wishlistDao.upsert(
            item.copy(
                status = WishlistEntity.STATUS_SKIPPED,
                updatedAt = System.currentTimeMillis()
            )
        )
        runCatching { ReminderScheduler.cancelImpulseReminder(context, item.id) }
        runCatching { onLocalMutation() }
    }

    suspend fun markBought(item: WishlistEntity) {
        wishlistDao.upsert(
            item.copy(
                status = WishlistEntity.STATUS_BOUGHT,
                updatedAt = System.currentTimeMillis()
            )
        )
        runCatching { ReminderScheduler.cancelImpulseReminder(context, item.id) }
        runCatching { onLocalMutation() }
    }

    suspend fun markBoughtById(itemId: String) {
        val existing = wishlistDao.getById(itemId) ?: return
        markBought(existing)
    }

    suspend fun restoreToCooling(item: WishlistEntity) {
        val now = System.currentTimeMillis()
        val restored = item.copy(
            status = WishlistEntity.STATUS_COOLING,
            unlockAt = now + WishlistEntity.COOLING_DURATION_MILLIS,
            updatedAt = now
        )
        wishlistDao.upsert(restored)
        runCatching {
            ReminderScheduler.scheduleImpulseReminder(
                context = context,
                itemId = restored.id,
                itemName = restored.itemName,
                price = restored.price,
                delayMillis = WishlistEntity.COOLING_DURATION_MILLIS
            )
        }
        runCatching { onLocalMutation() }
    }

    suspend fun deleteItem(itemId: String) {
        wishlistDao.softDeleteById(itemId, System.currentTimeMillis())
        runCatching { ReminderScheduler.cancelImpulseReminder(context, itemId) }
        runCatching { onLocalMutation() }
    }
}
