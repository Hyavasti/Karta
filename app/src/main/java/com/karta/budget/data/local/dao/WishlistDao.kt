package com.karta.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.karta.budget.data.local.entity.WishlistEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WishlistDao {

    @Upsert
    suspend fun upsert(item: WishlistEntity)

    @Query("UPDATE wishlist SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :itemId")
    suspend fun softDeleteById(itemId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE wishlist SET status = 'SKIPPED', updatedAt = :updatedAt WHERE id = :itemId AND isDeleted = 0 AND status = 'COOLING'")
    suspend fun markSkippedIfCooling(itemId: String, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("DELETE FROM wishlist")
    suspend fun deleteAll()

    @Query("SELECT * FROM wishlist")
    suspend fun getAllForSync(): List<WishlistEntity>

    @Query("SELECT * FROM wishlist WHERE id = :itemId LIMIT 1")
    suspend fun getById(itemId: String): WishlistEntity?

    @Query("SELECT * FROM wishlist WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun observeAllItems(): Flow<List<WishlistEntity>>

    @Query("SELECT COALESCE(SUM(price), 0.0) FROM wishlist WHERE isDeleted = 0 AND status = 'SKIPPED'")
    fun observeSavedByWaitingTotal(): Flow<Double>
}
