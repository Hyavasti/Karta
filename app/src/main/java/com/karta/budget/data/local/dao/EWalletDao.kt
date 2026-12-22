package com.karta.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import androidx.room.Upsert
import com.karta.budget.data.local.entity.EWalletEntity
import kotlinx.coroutines.flow.Flow

data class EWalletWithSpend(
    @Embedded
    val eWallet: EWalletEntity,
    val totalSpent: Double
) {
    val availableBalance: Double
        get() = eWallet.balance - totalSpent
}

@Dao
interface EWalletDao {

    @Upsert
    suspend fun upsert(eWallet: EWalletEntity)

    @Query("UPDATE ewallets SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :eWalletId")
    suspend fun softDeleteById(eWalletId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM ewallets")
    suspend fun deleteAll()

    @Query("SELECT * FROM ewallets")
    suspend fun getAllForSync(): List<EWalletEntity>

    @Query("SELECT * FROM ewallets WHERE id = :eWalletId LIMIT 1")
    suspend fun getById(eWalletId: String): EWalletEntity?

    @Query("SELECT * FROM ewallets WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun observeAllEWallets(): Flow<List<EWalletEntity>>

    @Query(
        """
        SELECT w.*,
            COALESCE(SUM(CASE WHEN e.id IS NOT NULL AND e.isDeleted = 0 THEN e.amount ELSE 0.0 END), 0.0) AS totalSpent
        FROM ewallets w
        LEFT JOIN expenses e ON e.eWalletId = w.id
        WHERE w.isDeleted = 0
        GROUP BY w.id
        ORDER BY w.createdAt DESC
        """
    )
    fun observeAllEWalletsWithSpend(): Flow<List<EWalletWithSpend>>

    @Query(
        """
        SELECT w.*,
            COALESCE(SUM(CASE WHEN e.id IS NOT NULL AND e.isDeleted = 0 THEN e.amount ELSE 0.0 END), 0.0) AS totalSpent
        FROM ewallets w
        LEFT JOIN expenses e ON e.eWalletId = w.id
        WHERE w.isDeleted = 0 AND w.id = :eWalletId
        GROUP BY w.id
        LIMIT 1
        """
    )
    fun observeEWalletWithSpend(eWalletId: String): Flow<EWalletWithSpend?>
}
