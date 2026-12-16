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

    @Query("DELETE FROM cash_entries WHERE id = :entryId")
    suspend fun deleteById(entryId: Long)

    @Query("DELETE FROM cash_entries")
    suspend fun deleteAll()

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM cash_entries")
    fun observeTotalCashAdded(): Flow<Double>

    @Query("SELECT * FROM cash_entries ORDER BY timestamp DESC")
    fun observeAllEntries(): Flow<List<CashEntryEntity>>
}
