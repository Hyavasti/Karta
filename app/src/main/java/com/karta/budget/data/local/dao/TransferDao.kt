package com.karta.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.karta.budget.data.local.entity.TransferEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransferDao {

    @Upsert
    suspend fun upsert(transfer: TransferEntity)

    @Query("UPDATE transfers SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :transferId")
    suspend fun softDeleteById(transferId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM transfers")
    suspend fun deleteAll()

    @Query("SELECT * FROM transfers")
    suspend fun getAllForSync(): List<TransferEntity>

    @Query("SELECT * FROM transfers WHERE id = :transferId LIMIT 1")
    suspend fun getById(transferId: String): TransferEntity?

    @Query("SELECT * FROM transfers WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun observeAllTransfers(): Flow<List<TransferEntity>>

    @Query(
        """
        SELECT * FROM transfers
        WHERE isDeleted = 0
            AND ((fromType = :accountType AND fromId = :accountId)
                OR (toType = :accountType AND toId = :accountId))
        ORDER BY createdAt DESC
        """
    )
    fun observeTransfersForAccount(
        accountType: String,
        accountId: String
    ): Flow<List<TransferEntity>>
}
