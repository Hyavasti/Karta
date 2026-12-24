package com.karta.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.karta.budget.data.local.entity.WalletAdjustmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletAdjustmentDao {

    @Upsert
    suspend fun upsert(adjustment: WalletAdjustmentEntity)

    @Query(
        """
        SELECT * FROM wallet_adjustments
        WHERE accountType = :accountType AND accountId = :accountId
        ORDER BY timestamp DESC
        """
    )
    fun observeForAccount(
        accountType: String,
        accountId: String
    ): Flow<List<WalletAdjustmentEntity>>

    @Query("DELETE FROM wallet_adjustments")
    suspend fun deleteAll()
}
