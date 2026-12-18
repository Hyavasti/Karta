package com.karta.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.karta.budget.data.local.entity.CashEntryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Reactive data access object for [CashEntryEntity] inflows and totals.
 */
@Dao
interface CashDao {

    @Upsert
    suspend fun upsert(entry: CashEntryEntity): Long

    @Delete
    suspend fun delete(entry: CashEntryEntity)

    @Query("UPDATE cash_entries SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :entryId")
    suspend fun softDeleteById(entryId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM cash_entries WHERE id = :entryId")
    suspend fun deleteById(entryId: Long)

    @Query("DELETE FROM cash_entries")
    suspend fun deleteAll()

    @Query("SELECT * FROM cash_entries")
    suspend fun getAllForSync(): List<CashEntryEntity>

    @Query("SELECT * FROM cash_entries WHERE id = :entryId LIMIT 1")
    suspend fun getById(entryId: Long): CashEntryEntity?

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM cash_entries WHERE isDeleted = 0")
    fun observeTotalCashAdded(): Flow<Double>

    @Query("SELECT * FROM cash_entries WHERE isDeleted = 0 ORDER BY timestamp DESC")
    fun observeAllEntries(): Flow<List<CashEntryEntity>>
}
