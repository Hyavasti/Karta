package com.karta.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.karta.budget.data.local.entity.SplitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SplitDao {

    @Upsert
    suspend fun upsert(split: SplitEntity)

    @Query("UPDATE splits SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :splitId")
    suspend fun softDeleteById(splitId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM splits")
    suspend fun deleteAll()

    @Query("SELECT * FROM splits")
    suspend fun getAllForSync(): List<SplitEntity>

    @Query("SELECT * FROM splits WHERE id = :splitId LIMIT 1")
    suspend fun getById(splitId: String): SplitEntity?

    @Query("SELECT * FROM splits WHERE isDeleted = 0 AND isPaid = 0 ORDER BY createdAt DESC")
    fun observeUnpaidSplits(): Flow<List<SplitEntity>>

    @Query("SELECT * FROM splits WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun observeAllSplits(): Flow<List<SplitEntity>>

    @Query(
        """
        SELECT * FROM splits
        WHERE isDeleted = 0 AND isPaid = 1
            AND paidToType = :accountType AND paidToId = :accountId
        ORDER BY updatedAt DESC
        """
    )
    fun observePaidSplitsForAccount(
        accountType: String,
        accountId: String
    ): Flow<List<SplitEntity>>
}
